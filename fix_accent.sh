#!/bin/bash
set -e

if ! grep -q "accentIndex" app/src/main/java/com/example/anu/data/AnuPrefs.kt; then
    sed -i '$d' app/src/main/java/com/example/anu/data/AnuPrefs.kt
    cat << 'INNER' >> app/src/main/java/com/example/anu/data/AnuPrefs.kt

    var accentIndex: Int
        get() = prefs.getInt("accent_index", 0)
        set(value) = prefs.edit().putInt("accent_index", value).apply()
}
INNER
fi

git add app/src/main/java/com/example/anu/data/AnuPrefs.kt
git commit -m "Add missing accentIndex property to AnuPrefs.kt"
git push -u origin main
echo "✅ Fixed accentIndex and pushed!"
