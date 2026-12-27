@echo off
set ANDROID_HOME=C:\Users\AMCE\AppData\Local\Android\Sdk
"C:\Program Files\Git\bin\bash.exe" -lc "cd /c/Users/AMCE/AppData/Local/Temp/opencode/maaseecare-work && ./gradlew assembleDebug --no-daemon --console=plain"
