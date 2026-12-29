#!/bin/bash
# Privacy test. Needs a JDK and the android-23 jar from libandroid-23-java.
set -e; cd "$(dirname "$0")/.."; O=$(mktemp -d); S=src/com/saimvibecoder/typewriterkeyboard; J=/usr/lib/android-sdk/platforms/android-23/android.jar
javac -nowarn -cp $J -d $O $S/{Suggester,Editor,FieldRules}.java tests/PrivacyTest.java
java -cp $O com.saimvibecoder.typewriterkeyboard.PrivacyTest
