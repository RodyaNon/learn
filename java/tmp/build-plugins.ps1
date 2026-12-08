# 不想要 jar 就删掉最后两行，demo 里直接用 out\v1、out\v2 目录（URLClassLoader 支持目录）。

$root  = "D:\Projects\intellij\learn"
# java 21
$javac = "D:\develop\IntelliJ IDEA 2025.2.2\jbr\bin\javac.exe"
$cp    = "$root\java\common\target\classes"
$out   = "$root\java\tmp\out"

& $javac -encoding UTF-8 -cp $cp -d "$out\v1" "$root\java\tmp\com\rodya\clazzloader\v1\VersionGreeting.java"
& $javac -encoding UTF-8 -cp $cp -d "$out\v2" "$root\java\tmp\com\rodya\clazzloader\v2\VersionGreeting.java"

# 实验2：宿主侧的“旧版本”，和 v1 共用同一个全限定名（文件不存在就跳过）
$hostSrc = "$root\java\tmp\host\com\rodya\clazzloader\v1\VersionGreeting.java"
if (Test-Path $hostSrc) {
    & $javac -encoding UTF-8 -cp $cp -d "$out\host" $hostSrc
}

#jar --create --file "$out\plugin-v1.jar" -C "$out\v1" .
#jar --create --file "$out\plugin-v2.jar" -C "$out\v2" .
