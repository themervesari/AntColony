@echo off
echo Building and running the Ant Colony Optimization program...
dotnet build
if %errorlevel% == 0 (
    echo Build successful!
    echo Running the program...
    echo.
    dotnet run
) else (
    echo Build failed. Please check the code for errors.
)
pause