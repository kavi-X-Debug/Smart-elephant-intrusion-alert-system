@REM ----------------------------------------------------------------------------
@REM Licensed to the Apache Software Foundation (ASF) under one
@REM or more contributor license agreements.  See the NOTICE file
@REM distributed with this work for additional information
@REM regarding copyright ownership.  The ASF licenses this file
@REM to you under the Apache License, Version 2.0 (the
@REM "License"); you may not use this file except in compliance
@REM with the License.  You may obtain a copy of the License at
@REM
@REM    https://www.apache.org/licenses/LICENSE-2.0
@REM
@REM Unless required by applicable law or agreed to in writing,
@REM software distributed under the License is distributed on an
@REM "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
@REM KIND, either express or implied.  See the License for the
@REM specific language governing permissions and limitations
@REM under the License.
@REM ----------------------------------------------------------------------------

@REM Begin all REM://
@echo off

@REM Set title
title Maven Wrapper

set WRAPPER_JAR="%~dp0\.mvn\wrapper\maven-wrapper.jar"
set WRAPPER_PROPERTIES="%~dp0\.mvn\wrapper\maven-wrapper.properties"
set MAVEN_PROJECTBASEDIR=%~dp0

@REM Find java.exe
if defined JAVA_HOME goto findJavaFromJavaHome

set JAVA_EXE=java.exe
%JAVA_EXE% -version >NUL 2>&1
if "%ERRORLEVEL%" == "0" goto findMavenDist
echo ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH. >&2
echo Please set the JAVA_HOME variable in your environment to match the location of your Java installation. >&2
goto error

:findJavaFromJavaHome
set JAVA_HOME=%JAVA_HOME:"=%
set JAVA_EXE=%JAVA_HOME%\bin\java.exe

if exist "%JAVA_EXE%" goto findMavenDist
echo ERROR: JAVA_HOME is set to an invalid directory: %JAVA_HOME% >&2
echo Please set the JAVA_HOME variable in your environment to match the location of your Java installation. >&2
goto error

:findMavenDist
set WRAPPER_LAUNCHER=org.apache.maven.wrapper.MavenWrapperMain

@REM Extension to allow automatically downloading the maven-wrapper.jar
if exist %WRAPPER_JAR% goto runWrapper

@REM Download maven-wrapper.jar
for /f "tokens=2 delims==" %%a in ('findstr /i "wrapperUrl" %WRAPPER_PROPERTIES%') do set WRAPPER_URL=%%a

echo Downloading Maven Wrapper from %WRAPPER_URL% ...
powershell -Command "(New-Object Net.WebClient).DownloadFile('%WRAPPER_URL%', '%WRAPPER_JAR%')"
if "%ERRORLEVEL%" == "0" goto runWrapper
echo ERROR: Failed to download Maven Wrapper >&2
goto error

@REM Download Maven distribution
:runWrapper
for /f "tokens=2 delims==" %%a in ('findstr /i "distributionUrl" %WRAPPER_PROPERTIES%') do set MAVEN_DIST_URL=%%a

set MAVEN_HOME=%USERPROFILE%\.m2\wrapper\dists\apache-maven-3.9.6
if exist "%MAVEN_HOME%\bin\mvn.cmd" goto runMaven

echo Downloading Maven from %MAVEN_DIST_URL% ...
set MAVEN_ZIP=%TEMP%\apache-maven-3.9.6-bin.zip
powershell -Command "(New-Object Net.WebClient).DownloadFile('%MAVEN_DIST_URL%', '%MAVEN_ZIP%')"
if not "%ERRORLEVEL%" == "0" (
    echo ERROR: Failed to download Maven >&2
    goto error
)

echo Extracting Maven...
powershell -Command "Expand-Archive -Path '%MAVEN_ZIP%' -DestinationPath '%USERPROFILE%\.m2\wrapper\dists' -Force"
if not "%ERRORLEVEL%" == "0" (
    echo ERROR: Failed to extract Maven >&2
    goto error
)

:runMaven
set MAVEN_CMD="%MAVEN_HOME%\bin\mvn.cmd"
%MAVEN_CMD% %*
goto end

:error
set ERROR_CODE=1

:end
exit /b %ERROR_CODE%
