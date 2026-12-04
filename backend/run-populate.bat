@echo off
echo Executando script de population da base de dados...
echo.

REM Assumindo que o PostgreSQL está na porta padrão 5432
REM Ajuste os parâmetros conforme sua configuração

psql -h localhost -p 7654 -U postgres -d dmsdb -f populate.sql

echo.
echo Script executado! Verifique os resultados acima.
pause
