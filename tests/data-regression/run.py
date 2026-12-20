#!/usr/bin/env python3
"""Compile actual production sources with explicit JVM-only Android/DataStore doubles.
No Gradle, network dependencies or Android runtime. Only loopback HTTP is used.
"""
from pathlib import Path
import argparse, hashlib, json, os, subprocess, zipfile

ROOT = Path(__file__).resolve().parents[2]
p = argparse.ArgumentParser()
p.add_argument('--case', default='all')
p.add_argument('--source-root', type=Path, default=ROOT, help='Exact source tree to compile, e.g. read-only baseline export')
p.add_argument('--out', type=Path, required=True)
a = p.parse_args()
a.out.mkdir(parents=True, exist_ok=True)
cache = Path.home() / '.gradle/caches/modules-2/files-2.1'
def dep(group, name, version):
    return str(next((cache / group / name / version).glob('*/*.jar')))
compiler = [dep('org.jetbrains.kotlin', n, v) for n,v in [('kotlin-compiler-embeddable','2.2.0'),('kotlin-stdlib','2.2.0'),('kotlin-script-runtime','2.2.0'),('kotlin-reflect','1.6.10')]]
stdlib = dep('org.jetbrains.kotlin','kotlin-stdlib','2.2.0')
coroutines = dep('org.jetbrains.kotlinx','kotlinx-coroutines-core-jvm','1.8.1')
ann = dep('org.jetbrains','annotations','13.0')
cp = ':'.join([stdlib,coroutines,ann,dep('net.sf.kxml','kxml2','2.3.0'),dep('org.json','json','20180813')])
compiler += [coroutines,ann,dep('org.jetbrains.intellij.deps','trove4j','1.0.20181211')]
classes = a.out / 'java-classes'
classes.mkdir(exist_ok=True)
subprocess.run(['javac','-d',str(classes),str(Path(__file__).parent/'Cursor.java')],check=True)
cp += ':' + str(classes)
src = a.source_root.resolve() / 'app/src/main/java/nl/jelle/radiomuziek'
names = ['podcast/PodcastRepository.kt','podcast/PodcastFeedParser.kt','podcast/PodcastModels.kt','recording/RecordingRepository.kt','recording/RecordingReceiver.kt','recording/RecordingDatabaseHelper.kt','recording/RecordingModels.kt','recording/RecordingRuleSerializer.kt','recording/JsonMiniParser.kt','recording/WishlistRepository.kt','recording/WishlistModels.kt','recording/WishlistSerializer.kt','recording/RecordingUtils.kt','util/SearchUtils.kt']
sources = [src/n for n in names] + sorted(Path(__file__).parent.glob('*.kt'))
jar = a.out / 'regressions.jar'
command = ['java','-cp',':'.join(compiler),'org.jetbrains.kotlin.cli.jvm.K2JVMCompiler','-no-stdlib','-no-reflect','-classpath',cp,'-jvm-target','17','-d',str(jar)] + list(map(str,sources))
(a.out/'compile-command.json').write_text(json.dumps(command,indent=2))
r = subprocess.run(command,capture_output=True,text=True,timeout=120)
(a.out/'compile.txt').write_text(r.stdout+r.stderr)
if r.returncode:
    print(r.stdout+r.stderr); raise SystemExit(r.returncode)
with zipfile.ZipFile(jar, 'a') as archive:
    archive.writestr('META-INF/services/kotlinx.coroutines.internal.MainDispatcherFactory', 'regression.ReceiverMainFactory\n')
command = ['java','-Dkotlinx.coroutines.fast.service.loader=false','-cp',str(jar)+':'+cp,'regression.RegressionKt',a.case,str(a.out/'runtime')]
(a.out/'run-command.json').write_text(json.dumps(command,indent=2))
r = subprocess.run(command,capture_output=True,text=True,timeout=120)
(a.out/'results.txt').write_text(r.stdout+r.stderr)
print(r.stdout+r.stderr)
(a.out/'manifest.json').write_text(json.dumps({'sources':{str(s):hashlib.sha256(s.read_bytes()).hexdigest() for s in sources + [Path(__file__).parent/'Cursor.java']}, 'source_root':str(a.source_root.resolve()), 'gradle':False,'android_runtime':False,'storage_classification':'path-root double: relative and internal paths unknown; only registered external roots expose mount state; not Android runtime proof','receiver_dispatcher':'queued JVM MainDispatcherFactory; Android fast loader disabled; alarm/service/activity doubles','runner_sha256':hashlib.sha256(Path(__file__).read_bytes()).hexdigest(),'sqlite':'map-backed test double; no SQL engine or transaction proof','datastore':'serialized edit test double; no real DataStore persistence','exit':r.returncode},indent=2))
raise SystemExit(r.returncode)
