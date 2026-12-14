#!/bin/bash
set -e

sed -i 's|android:icon="@mipmap/ic_launcher"|android:icon="@android:drawable/sym_def_app_icon"|g' app/src/main/AndroidManifest.xml
sed -i 's|android:roundIcon="@mipmap/ic_launcher_round"|android:roundIcon="@android:drawable/sym_def_app_icon"|g' app/src/main/AndroidManifest.xml
sed -i 's|android:theme="@style/Theme.Material3.DayNight.NoActionBar"|android:theme="@android:style/Theme.Material.NoActionBar"|g' app/src/main/AndroidManifest.xml

git add app/src/main/AndroidManifest.xml
git commit -m "Fix icon and theme resource references in AndroidManifest.xml"
git push -u origin main
echo "✅ Manifest resources fixed and pushed!"
