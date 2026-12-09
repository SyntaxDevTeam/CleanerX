import json
import os
from pathlib import Path
import tempfile
import unittest
import io
import struct
import zipfile
from unittest.mock import patch
import pipeline

class ContractTests(unittest.TestCase):
    def test_snapshot_with_optional_revision(self):
        for value in ('1.5.9-SNAPSHOT','1.9.1-R0.1-SNAPSHOT','1.0-SNAPSHOT-12'):
            self.assertEqual(pipeline.channel(value), 'snapshot')
    def test_same_version_always_remains_snapshot(self):
        self.assertEqual([pipeline.channel('1.0-SNAPSHOT') for _ in range(3)], ['snapshot']*3)
    def test_non_snapshot_never_becomes_stable_release(self):
        for value in ('1.0','1.0-DEV','1.0-WIP','1.0-BETA','1.0-RC1'):
            self.assertEqual(pipeline.channel(value),'dev')
    def test_version_set_excludes_other_numbers_and_comments(self):
        with tempfile.TemporaryDirectory() as temp:
            root=Path(temp)
            (root/'checker.kt').write_text('val SUPPORTED_VERSIONS = setOf(SemanticVersion(1,21,0), SemanticVersion(26,3,0))\n// SemanticVersion(99,99,99)\nval unrelated = SemanticVersion(1,2,3)')
            with patch.object(pipeline,'ROOT',root):
                self.assertEqual(pipeline.versions('checker.kt'), ['1.21','26.3'])
    def test_invalid_or_empty_compatibility_fails_closed(self):
        with tempfile.TemporaryDirectory() as temp:
            root=Path(temp)
            with patch.object(pipeline,'ROOT',root):
                for source in ('val SUPPORTED_VERSIONS = setOf()', 'val SUPPORTED_VERSIONS = setOf(other())', '"26.3"'):
                    (root/'checker.kt').write_text(source)
                    with self.assertRaises(ValueError): pipeline.versions('checker.kt')
    def test_proxy_does_not_claim_backend_versions(self):
        self.assertEqual(pipeline.versions(''),[])
    def test_modified_candidate_cannot_be_published(self):
        with tempfile.TemporaryDirectory() as temp:
            root=Path(temp)
            path=root/'dist/paper/plugin.jar'
            path.parent.mkdir(parents=True)
            path.write_bytes(b'original')
            p={'id':'paper','filename':'plugin.jar','sha256':pipeline.sha256(path),'size':8}
            with patch.object(pipeline,'ROOT',root):
                self.assertEqual(pipeline.check_artifact(p),path)
                path.write_bytes(b'modified')
                with self.assertRaises(ValueError): pipeline.check_artifact(p)
    def test_dev_matrix_skips_runtime_without_network(self):
        with tempfile.TemporaryDirectory() as temp:
            root=Path(temp)
            (root/'gradle').mkdir()
            (root/'gradle/libs.versions.toml').write_text('[versions]\n')
            (root/'dist').mkdir()
            with patch.object(pipeline,'ROOT',root), patch.object(pipeline,'manifest',return_value=[{'channel':'dev'}]), patch.object(pipeline,'check_artifact'), patch.object(pipeline,'request_json') as network, patch.dict(os.environ,{'GITHUB_OUTPUT':str(root/'output')}):
                pipeline.plan()
                network.assert_not_called()
                self.assertIn('has_snapshot=false',(root/'output').read_text())
    def test_snapshot_matrix_covers_every_declared_primary_version(self):
        with tempfile.TemporaryDirectory() as temp:
            root=Path(temp)
            (root/'gradle').mkdir()
            (root/'gradle/libs.versions.toml').write_text('[versions]\n')
            (root/'dist').mkdir()
            p={'id':'paper','channel':'snapshot','platform':'paper','game_versions':['1.20.6','26.3'],'folia':False}
            with patch.object(pipeline,'ROOT',root), patch.object(pipeline,'manifest',return_value=[p]), patch.object(pipeline,'check_artifact'), patch.object(pipeline,'request_json',return_value={'versions':{'test':['1.20.6','26.3']}}), patch.dict(os.environ,{'GITHUB_OUTPUT':str(root/'output')}):
                pipeline.plan()
                rows=json.loads((root/'dist/coverage.json').read_text())['include']
                self.assertEqual([row['version'] for row in rows],p['game_versions'])
    def test_spigot_aliases_do_not_claim_exact_version_coverage(self):
        with tempfile.TemporaryDirectory() as temp:
            root=Path(temp)
            (root/'gradle').mkdir()
            (root/'gradle/libs.versions.toml').write_text('[versions]\n')
            (root/'dist').mkdir()
            aliases = {'1.21':'1.21.1','1.21.2':'1.21.3','1.21.7':'1.21.8',
                       '1.21.9':'1.21.10','26.1':'26.1.2','26.1.1':'26.1.2'}
            refs = {version: ref for ref, version in pipeline.SPIGOT_BUILD_DATA_VERSIONS.items()}
            targets = list(aliases) + list(dict.fromkeys(aliases.values()))
            p={'id':'spigot','channel':'snapshot','platform':'spigot','game_versions':targets,'folia':False}
            def revision(url):
                version = url.rsplit('/',1)[1].removesuffix('.json')
                return {'refs':{'BuildData':refs[aliases.get(version,version)]}}
            with patch.object(pipeline,'ROOT',root), patch.object(pipeline,'manifest',return_value=[p]), patch.object(pipeline,'check_artifact'), patch.object(pipeline,'request_json',side_effect=revision), patch.dict(os.environ,{'GITHUB_OUTPUT':str(root/'output')}):
                pipeline.plan()
                coverage=json.loads((root/'dist/coverage.json').read_text())
                self.assertEqual(p['declared_game_versions'],targets)
                self.assertEqual(p['game_versions'],list(dict.fromkeys(aliases.values())))
                self.assertEqual({row['version']:row['actual_version'] for row in coverage['unavailable']},aliases)
                self.assertEqual([row['version'] for row in coverage['include']],p['game_versions'])

    def test_new_spigot_revision_is_not_excluded_by_old_alias_name(self):
        with tempfile.TemporaryDirectory() as temp:
            root=Path(temp)
            (root/'gradle').mkdir()
            (root/'gradle/libs.versions.toml').write_text('[versions]\n')
            (root/'dist').mkdir()
            p={'id':'spigot','channel':'snapshot','platform':'spigot','game_versions':['1.21.7'],'folia':False}
            with patch.object(pipeline,'ROOT',root), patch.object(pipeline,'manifest',return_value=[p]), patch.object(pipeline,'check_artifact'), patch.object(pipeline,'request_json',return_value={'refs':{'BuildData':'a'*40}}), patch.dict(os.environ,{'GITHUB_OUTPUT':str(root/'output')}):
                pipeline.plan()
                coverage=json.loads((root/'dist/coverage.json').read_text())
                self.assertEqual(p['game_versions'],['1.21.7'])
                self.assertEqual(coverage['unavailable'],[])
    def test_missing_folia_coverage_blocks_snapshot(self):
        with tempfile.TemporaryDirectory() as temp:
            root=Path(temp)
            (root/'gradle').mkdir()
            (root/'gradle/libs.versions.toml').write_text('[versions]\n')
            (root/'dist').mkdir()
            p={'id':'paper','channel':'snapshot','platform':'paper','game_versions':['26.3'],'folia':True}
            with patch.object(pipeline,'ROOT',root), patch.object(pipeline,'manifest',return_value=[p]), patch.object(pipeline,'check_artifact'), patch.object(pipeline,'request_json',side_effect=[{'versions':{'26':['26.3']}},{'versions':{'1.21':['1.21.8']}}]):
                with self.assertRaises(ValueError): pipeline.plan()
    def test_publish_requires_token(self):
        with patch.dict(os.environ,{'BUILD_CI_TOKEN':''}):
            with self.assertRaisesRegex(ValueError,'Missing BUILD_CI_TOKEN'): pipeline.publish()
    def test_no_prerelease_for_dev(self):
        with patch.object(pipeline,'manifest',return_value=[{'channel':'dev'}]), patch.object(pipeline.subprocess,'run') as command:
            pipeline.release()
            command.assert_not_called()

    def test_unavailable_paper_version_is_reported_and_not_advertised(self):
        with tempfile.TemporaryDirectory() as temp:
            root=Path(temp)
            (root/'gradle').mkdir()
            (root/'gradle/libs.versions.toml').write_text('[versions]\n')
            (root/'dist').mkdir()
            p={'id':'paper','channel':'snapshot','platform':'paper','game_versions':['1.21.2','26.3'],'folia':False}
            with patch.object(pipeline,'ROOT',root), patch.object(pipeline,'manifest',return_value=[p]), patch.object(pipeline,'check_artifact'), patch.object(pipeline,'request_json',return_value={'versions':{'26':['26.3']}}), patch.dict(os.environ,{'GITHUB_OUTPUT':str(root/'output')}):
                pipeline.plan()
                coverage=json.loads((root/'dist/coverage.json').read_text())
                self.assertEqual(p['game_versions'],['26.3'])
                self.assertEqual(coverage['unavailable'][0]['version'],'1.21.2')
                matrix=json.loads((root/'output').read_text().splitlines()[0].split('=',1)[1])
                self.assertEqual(set(matrix),{'include'})

    def test_java21_bytecode_gate(self):
        def classfile(major, minor=0):
            return struct.pack('>IHH', 0xCAFEBABE, minor, major)

        def verify(entries):
            archive = io.BytesIO()
            with zipfile.ZipFile(archive, 'w') as jar:
                for path, data in entries.items():
                    jar.writestr(path, data)
            with zipfile.ZipFile(archive) as jar:
                return pipeline.verify_java21_bytecode(jar)

        self.assertEqual(verify({'Plugin.class':classfile(65),
                                 'dependency/Library.class':classfile(52),
                                 'META-INF/versions/21/Plugin.class':classfile(65),
                                 'META-INF/versions/25/Plugin.class':classfile(69)}), 3)
        for path, data in [('Plugin.class',classfile(69)),
                           ('dependency/Library.class',classfile(66)),
                           ('META-INF/versions/21/Plugin.class',classfile(69)),
                           ('Plugin.class',classfile(65,65535))]:
            with self.subTest(path=path, data=data):
                with self.assertRaisesRegex(ValueError,'Java 21 incompatible classes'):
                    verify({path:data})
        with self.assertRaisesRegex(ValueError,'Invalid class header'):
            verify({'Plugin.class':b'invalid'})
        with self.assertRaisesRegex(ValueError,'contains no Java classes'):
            verify({'plugin.yml':b'name: CleanerX'})

    def test_cleanerx_product_contract(self):
        products = pipeline.config()
        self.assertEqual({p['platform'] for p in products}, {'paper', 'spigot'})
        for p in products:
            self.assertEqual(p['project'], 'cleanerx')
            self.assertEqual(p['archive_base'], p['artifact_base'])
            self.assertEqual(p['gradle_project'], ':' + p['archive_base'])
            self.assertTrue(pipeline.versions(p['version_source']))

    def test_mixed_channels_publish_all_to_build_explorer_only_snapshot_to_github(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            records = []
            for platform, version in (('paper', '1.5.10-DEV'), ('spigot', '1.5.10-SNAPSHOT')):
                name = f'CleanerX-{platform.title()}-{version}.jar'
                product = 'cleanerx-' + platform
                jar = root / 'dist' / product / name
                jar.parent.mkdir(parents=True)
                jar.write_bytes(platform.encode())
                records.append({'id':product, 'project':'cleanerx', 'platform':platform,
                    'family':'server', 'version':version, 'channel':pipeline.channel(version),
                    'filename':name, 'game_versions':['26.3'], 'sha256':pipeline.sha256(jar),
                    'size':jar.stat().st_size})
            (root/'dist/manifest.json').write_text(json.dumps(records))
            (root/'dist/coverage.json').write_text(json.dumps({'include':[],'unavailable':[]}))
            env = {'BUILD_CI_TOKEN':'test-token', 'GITHUB_SHA':'a'*40, 'GITHUB_BEFORE':'',
                   'GITHUB_RUN_ID':'1', 'GITHUB_RUN_NUMBER':'2', 'GITHUB_REF_NAME':'main',
                   'GITHUB_REPOSITORY':'SyntaxDevTeam/CleanerX'}
            with patch.object(pipeline,'ROOT',root), patch.dict(os.environ,env), patch.object(pipeline.subprocess,'check_output',return_value=''), patch.object(pipeline.subprocess,'run') as command:
                command.return_value.returncode = 1
                pipeline.publish()
                self.assertEqual(command.call_count, 2)
                for p, call in zip(records, command.call_args_list):
                    self.assertEqual(call.args[0][0], 'curl')
                    metadata = json.loads((root/'dist'/p['id']/'build-info.json').read_text())
                    self.assertEqual(metadata['channel'],p['channel'])
                    self.assertEqual(metadata['filename'],p['filename'])
                command.reset_mock()
                pipeline.release()
                self.assertEqual(command.call_count, 3)
                create = command.call_args_list[1].args[0]
                self.assertIn('--prerelease', create)
                self.assertIn('--latest=false', create)
                upload = command.call_args_list[2].args[0]
                jars = [Path(arg).name for arg in upload if arg.endswith('.jar')]
                self.assertEqual(jars, [records[1]['filename']])
                self.assertIn(records[1]['filename'], (root/'dist/SHA256SUMS').read_text())
                self.assertNotIn(records[0]['filename'], (root/'dist/SHA256SUMS').read_text())

    def test_permission_catalog_is_staged_with_its_checksum(self):
        with tempfile.TemporaryDirectory() as temp:
            root=Path(temp)
            source=root/'build/permissions.json'
            source.parent.mkdir(parents=True)
            source.write_text(json.dumps({'schema':2,'version':'1.0-DEV','permissions':[{'node':'x.y'}]}))
            (root/'dist/paper').mkdir(parents=True)
            p={'id':'paper','project':'x','gradle_project':':x','version':'1.0-DEV','permission_catalog':'build/permissions.json'}
            with patch.object(pipeline,'ROOT',root):
                pipeline.stage_catalog(p, root/'dist/paper')
                self.assertEqual(p['catalog_file'],'permissions.json')
                self.assertEqual(pipeline.check_catalog(p),root/'dist/paper/permissions.json')
                (root/'dist/paper/permissions.json').write_text('{}')
                with self.assertRaisesRegex(ValueError,'changed after build'): pipeline.check_catalog(p)
    def test_permission_catalog_must_exist_match_the_version_and_be_a_catalog(self):
        with tempfile.TemporaryDirectory() as temp:
            root=Path(temp)
            (root/'build').mkdir()
            (root/'dist/paper').mkdir(parents=True)
            p={'id':'paper','project':'x','gradle_project':':x','version':'1.0-DEV','permission_catalog':'build/permissions.json'}
            with patch.object(pipeline,'ROOT',root):
                with self.assertRaisesRegex(ValueError,'missing'): pipeline.stage_catalog(dict(p), root/'dist/paper')
                for body, message in (('{','not JSON'), ('{"schema":3,"version":"1.0-DEV","permissions":[1]}','Not a permission catalog'),
                                      ('{"schema":2,"version":"0.9-DEV","permissions":[1]}','does not match')):
                    (root/'build/permissions.json').write_text(body)
                    with self.assertRaisesRegex(ValueError,message): pipeline.stage_catalog(dict(p), root/'dist/paper')
    def test_one_permission_catalog_per_project(self):
        pipeline.check_catalog_owners([{'id':'paper','project':'x','catalog_file':'permissions.json'},{'id':'spigot','project':'x'}])
        with self.assertRaisesRegex(ValueError,'Both paper and spigot'):
            pipeline.check_catalog_owners([{'id':'paper','project':'x','catalog_file':'p'},{'id':'spigot','project':'x','catalog_file':'p'}])
    def test_catalog_is_sent_after_the_jar_to_the_permissions_endpoint(self):
        with tempfile.TemporaryDirectory() as temp:
            root=Path(temp)
            (root/'dist/paper').mkdir(parents=True)
            (root/'dist/paper/plugin.jar').write_bytes(b'jar')
            (root/'dist/paper/permissions.json').write_text('{}')
            p={'id':'paper','project':'x','filename':'plugin.jar','sha256':pipeline.sha256(root/'dist/paper/plugin.jar'),'size':3,
               'channel':'dev','platform':'paper','family':'server','game_versions':[],'version':'1.0-DEV',
               'catalog_file':'permissions.json','catalog_sha256':pipeline.sha256(root/'dist/paper/permissions.json')}
            env={'BUILD_CI_TOKEN':'t','GITHUB_SHA':'a'*40,'GITHUB_RUN_ID':'1','GITHUB_RUN_NUMBER':'1','GITHUB_REF_NAME':'main'}
            with patch.object(pipeline,'ROOT',root), patch.object(pipeline,'manifest',return_value=[p]), patch.dict(os.environ,env), \
                 patch.object(pipeline.subprocess,'check_output',return_value=''), patch.object(pipeline.subprocess,'run') as command:
                pipeline.publish()
                urls=[next(arg for arg in call.args[0] if arg.startswith('https://')) for call in command.call_args_list]
                self.assertEqual(urls,['https://syntaxdevteam.pl/api/v2/builds/ci/x','https://syntaxdevteam.pl/api/v2/builds/ci/x/permissions'])


if __name__ == '__main__': unittest.main()
