/* Starts the bundled Java without a console window. */
#include <windows.h>
#include <wchar.h>
int WINAPI wWinMain(HINSTANCE a,HINSTANCE b,PWSTR c,int d){
    (void)a;(void)b;(void)c;(void)d;
    static wchar_t here[32768],java[32768],line[33000];
    DWORD n=GetModuleFileNameW(NULL,here,32000);while(n&&here[n-1]!=L'\\')n--;
    here[n]=0;wcscpy(java,here);wcscat(java,L"java\\bin\\javaw.exe");
    if(GetFileAttributesW(java)==INVALID_FILE_ATTRIBUTES){
        MessageBoxW(NULL,L"Some files are missing.\n\nUnpack the whole ZIP into a folder first, then start the game from there.",L"Exiled Kingdoms Recompiled",MB_ICONERROR);return 1;}
    wcscpy(line,L"\"");wcscat(line,java);wcscat(line,L"\" -Xmx64m -cp start.jar Start");
    SetCurrentDirectoryW(here);
    STARTUPINFOW s={0};PROCESS_INFORMATION p;s.cb=sizeof s;
    if(!CreateProcessW(java,line,NULL,NULL,FALSE,0,NULL,here,&s,&p)){MessageBoxW(NULL,L"Java could not be started.",L"Exiled Kingdoms Recompiled",MB_ICONERROR);return 1;}
    CloseHandle(p.hThread);CloseHandle(p.hProcess);return 0;
}
