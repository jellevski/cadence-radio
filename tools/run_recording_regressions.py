#!/usr/bin/env python3
"""Compile the complete production service with explicit Android boundary fixtures.
Uses cached Kotlin/coroutines and JUnit; never invokes Gradle or touches a device.
"""
import argparse
import os
from pathlib import Path
import subprocess
import json

ROOT = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser()
parser.add_argument("--case")
parser.add_argument("--label", default="verification")
parser.add_argument("--evidence-dir", type=Path, default=ROOT.parent / "evidence/recording")
args = parser.parse_args()
work = args.evidence_dir / args.label
work.mkdir(parents=True, exist_ok=True)
cache = Path.home() / ".gradle/caches/modules-2/files-2.1"
def dep(group, name, version):
    candidates = sorted((cache / group / name / version).glob("*/*.jar"))
    if not candidates:
        raise SystemExit(f"Missing cached dependency: {group}:{name}:{version}")
    return str(candidates[0])
stdlib = dep("org.jetbrains.kotlin", "kotlin-stdlib", "2.2.0")
coroutines = dep("org.jetbrains.kotlinx", "kotlinx-coroutines-core-jvm", "1.8.1")
annotations = dep("org.jetbrains", "annotations", "13.0")
compiler_cp = ":".join([
    dep("org.jetbrains.kotlin", "kotlin-compiler-embeddable", "2.2.0"), stdlib,
    dep("org.jetbrains.kotlin", "kotlin-script-runtime", "2.2.0"),
    dep("org.jetbrains.kotlin", "kotlin-reflect", "1.6.10"), coroutines, annotations,
    dep("org.jetbrains.intellij.deps", "trove4j", "1.0.20181211")])
lib = ROOT.parent / "evidence/m3u/lib"
junit = lib / "junit-4.13.2.jar"
hamcrest = lib / "hamcrest-core-1.3.jar"
if not junit.exists() or not hamcrest.exists():
    raise SystemExit(f"Missing JUnit jars in {lib}")
cp = ":".join([stdlib, coroutines, annotations, str(junit), str(hamcrest)])
production = ROOT / "app/src/main/java/nl/jelle/radiomuziek/recording"
sources = [production / name for name in ("RecordingService.kt", "RecordingModels.kt", "RecordingUtils.kt")]
sources += sorted((ROOT / "tools/recording-tests").rglob("*.kt"))
command = ["java", "-cp", compiler_cp, "org.jetbrains.kotlin.cli.jvm.K2JVMCompiler", "-no-stdlib", "-no-reflect", "-nowarn", "-classpath", cp, "-jvm-target", "17", "-d", str(work / "tests.jar")] + [str(p) for p in sources]
compile_result = subprocess.run(command, capture_output=True, text=True, timeout=120)
(work / "compile.log").write_text(compile_result.stdout + compile_result.stderr)
if compile_result.returncode:
    print(compile_result.stdout + compile_result.stderr)
    raise SystemExit(compile_result.returncode)
run_command = ["java", f"-Drecording.test.dir={work}", "-cp", str(work / "tests.jar") + ":" + cp, "nl.jelle.radiomuziek.recording.StandaloneTestMainKt"]
if args.case:
    run_command.append(args.case)
run = subprocess.run(run_command, capture_output=True, text=True, timeout=120)
(work / "results.log").write_text(run.stdout + run.stderr)
(work / "manifest.json").write_text(json.dumps({"gradle_executed": False, "device_used": False, "production_sources": [str(p) for p in sources[:3]], "compile_command": command, "run_command": run_command, "run_exit_code": run.returncode}, indent=2))
print(run.stdout + run.stderr)
raise SystemExit(run.returncode)
