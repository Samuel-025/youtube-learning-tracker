#!/bin/bash
cd "$(dirname "$0")/android" || exit 1
export GRADLE_USER_HOME="$PWD/.harness-scratch/gradle"
export TMPDIR="$PWD/.harness-scratch/tmp"
mkdir -p "$GRADLE_USER_HOME" "$TMPDIR"
export JAVA_OPTS="-Djava.io.tmpdir=$TMPDIR"
./gradlew :app:assembleDebug \
  -Pandroid.aapt2FromMavenOverride="$(cd .. && pwd)/.harness/aapt2" \
  --no-daemon \
  "-Dorg.gradle.jvmargs=-Xmx1536m -Djava.io.tmpdir=$TMPDIR" \
  -Dorg.gradle.workers.max=2 -Dorg.gradle.native=false \
  -Dorg.gradle.vfs.watch=false \
  -Dkotlin.compiler.execution.strategy=in-process 2>&1 | tail -n 30
ls -lh app/build/outputs/apk/debug/*.apk 2>/dev/null
