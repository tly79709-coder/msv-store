#!/bin/bash
set -e
cd /tmp/wapstore/j2me/parts
cat p1.java p1b.java p2.java p3a.java p3b.java p4.java p6a.java p6b.java p6c.java p6d.java p7.java p8.java p5_head.java i18n.java p5_tail.java emo.java > ../StoreMIDlet.java
cd /tmp/wapbuild
rm -rf stubsout && mkdir stubsout
javac -encoding UTF-8 -nowarn -d stubsout $(find stubs -name '*.java') 2>&1 | grep -v -E "JAVA_TOOL|_JAVA_OPT|^Note:" || true
rm -rf classes && mkdir classes
javac -encoding UTF-8 -source 8 -target 8 -g:none -cp stubsout -d classes /tmp/wapstore/j2me/StoreMIDlet.java 2>&1 | grep -v -E "JAVA_TOOL|_JAVA_OPT|^Note:|warning|^[0-9]+ warning" || true
ls classes | wc -l
