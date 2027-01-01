# usage: build.ps1 -Work DIR -Python python.exe -Ai REAL_ESRGAN_FOLDER (bc7.dll comes from make-bc7.sh)
#    DIR\setup is a copy of the setup folder, with the Steam Deck package of deck/build.sh as setup\deck\package.tar.gz. Everything stays in DIR.
# Runs the tests, then makes DIR\dist\Exiled-Kingdoms-Recompiled-Setup.exe. DIR\log.txt ends with DONE or FAILED.
param([Parameter(Mandatory)][string]$Work, [Parameter(Mandatory)][string]$Python, [Parameter(Mandatory)][string]$Ai)
$log = "$Work\log.txt"; "start" | Out-File $log -Encoding ascii
function Say($t) { $t | Out-File $log -Append -Encoding ascii }
New-Item -ItemType Directory -Force "$Work\tmp" | Out-Null
$env:TEMP = $env:TMP = "$Work\tmp"; $env:PIP_CACHE_DIR = "$Work\cache"; $env:PYINSTALLER_CONFIG_DIR = "$Work\cache\pyinstaller"; $env:PYTHONDONTWRITEBYTECODE = "1"
$py = "$Work\venv\Scripts\python.exe"
function Run($what, $line) { cmd /c "$line > `"$Work\$what.log`" 2>&1"; if ($LASTEXITCODE) { Say "FAILED $what"; exit 1 }; Say "ok $what" }
if (!(Test-Path $py)) { Run "venv" "`"$Python`" -m venv `"$Work\venv`"" }
$env:EK_AI = $Ai
Run "pip" "`"$py`" -m pip install --only-binary=:all: -r `"$Work\setup\windows\requirements.lock`""
Set-Location $Work
Run "tests" "`"$py`" -m unittest discover -s setup\tests"
Run "build" "`"$py`" -m PyInstaller --noconfirm --distpath `"$Work\dist`" --workpath `"$Work\work`" setup\windows\setup.spec"
Get-ChildItem "$Work\dist" | ForEach-Object { Say "$($_.Length) $((Get-FileHash $_.FullName).Hash.ToLower()) $($_.Name)" }
Say "DONE"
