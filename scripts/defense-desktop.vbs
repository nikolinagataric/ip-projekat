Option Explicit

Dim fso, shell, folder, script, action, command
Set fso = CreateObject("Scripting.FileSystemObject")
Set shell = CreateObject("WScript.Shell")
folder = fso.GetParentFolderName(WScript.ScriptFullName)
script = fso.BuildPath(folder, "defense-desktop.ps1")
action = "Start"
If WScript.Arguments.Count > 0 Then
    If WScript.Arguments(0) = "Stop" Then action = "Stop"
End If
command = "powershell.exe -NoProfile -NonInteractive -STA -File " & Chr(34) & script & Chr(34) & " -Action " & action
shell.Run command, 0, False
