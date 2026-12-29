# 构建 Android APK

`android/` 目录包含最小 WebView 封装：把 `../index.html` 放进 `assets/index.html` 即可打包。

## 目录准备

```bash
# 在 android/ 下建立标准工程结构（若从本仓库构建）
mkdir -p assets res/values src/com/niuma/converter
cp ../index.html assets/index.html
cp java/com/niuma/converter/MainActivity.java src/com/niuma/converter/
cp AndroidManifest.xml .
cp res/drawable-nodpi/ic_launcher.png res/drawable-nodpi/
```

## 手动打包（Android SDK Build-Tools 34.0.0）

```bash
BT=$ANDROID_HOME/build-tools/34.0.0
PLATFORM=$ANDROID_HOME/platforms/android-34/android.jar

$BT/aapt2 compile --dir res -o res.zip
$BT/aapt2 link -o base.apk -I "$PLATFORM" --manifest AndroidManifest.xml \
  --min-sdk-version 24 --target-sdk-version 34 --java gen res.zip --auto-add-overlay

javac -source 8 -target 8 -encoding UTF-8 -bootclasspath "$PLATFORM" \
  -d classes $(find src gen -name '*.java')
$BT/d8 --lib "$PLATFORM" --min-api 24 --output dex $(find classes -name '*.class')

(cd dex && zip -q ../base.apk classes.dex)
zip -q base.apk assets/index.html

$BT/zipalign -f 4 base.apk aligned.apk
keytool -genkeypair -keystore release.jks -alias converter -keyalg RSA -keysize 2048 -validity 10000
$BT/apksigner sign --ks release.jks --ks-key-alias converter --out 格式转换器.apk aligned.apk
```

也可以直接用 Android Studio 打开，按标准 Gradle 项目结构迁移后构建。仓库不包含签名密钥，请自行生成并妥善保管。
