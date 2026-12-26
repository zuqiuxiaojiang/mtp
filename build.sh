#!/bin/sh
set -e
mkdir -p classes libs
CP=$(find ~/.m2 /root/.gradle -name 'org.eclipse.jgit-6.9.0*.jar' 2>/dev/null | head -1)
[ -z "$CP" ] && CP=$(find / -name 'org.eclipse.jgit-6.9.0*.jar' 2>/dev/null | head -1)
javac -source 17 -target 17 -encoding UTF-8 -cp "$CP" -d classes $(find com -name '*.java')
cd classes && jar cf ../libs/mt-git.jar . && cd ..
cp libs/mt-git.jar mt-git.mtp
ls -l mt-git.mtp
