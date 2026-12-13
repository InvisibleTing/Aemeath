#!/usr/bin/env bash
# Crea la clave de firma de Aemeath y la guarda como secreto en GitHub.
# Se ejecuta UNA sola vez, en Codespaces, antes del primer "git push".
set -e

# Si la clave ya está guardada en GitHub, no crear otra: rompería las actualizaciones
if gh secret list 2>/dev/null | grep -q KEYSTORE_BASE64 || env -u GITHUB_TOKEN gh secret list 2>/dev/null | grep -q KEYSTORE_BASE64; then
  echo "Tu repositorio ya tiene su clave de firma guardada. No hace falta volver a ejecutar este script."
  exit 0
fi

if [ -f aemeath-firma.jks ]; then
  echo "Ya existe aemeath-firma.jks. No la vuelvo a crear para no perder tu firma."
  exit 0
fi

CLAVE=$(head -c 64 /dev/urandom | base64 | tr -dc 'A-Za-z0-9' | head -c 24)

echo "1/3  Creando la clave de firma..."
keytool -genkeypair -noprompt -keystore aemeath-firma.jks -alias aemeath \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -storepass "$CLAVE" -keypass "$CLAVE" -dname "CN=Aemeath" >/dev/null 2>&1
echo "$CLAVE" > aemeath-firma-clave.txt

guardar_secretos() {
  base64 -w0 aemeath-firma.jks | "$@" secret set KEYSTORE_BASE64 &&
  printf '%s' "$CLAVE" | "$@" secret set KEYSTORE_PASSWORD
}

echo "2/3  Guardando la clave como secreto en GitHub..."
if ! guardar_secretos gh 2>/dev/null; then
  echo
  echo "GitHub pide que inicies sesión una vez para poder guardar secretos."
  echo "Sigue las instrucciones: copia el código que aparece y ábrelo en github.com/login/device"
  echo
  env -u GITHUB_TOKEN gh auth login -h github.com -p https -w -s repo
  guardar_secretos env -u GITHUB_TOKEN gh
fi

echo "3/3  ¡Listo!"
echo
echo "IMPORTANTE: descarga y guarda en un lugar seguro estos dos archivos"
echo "(clic derecho sobre cada uno en el explorador de la izquierda > Download):"
echo "   aemeath-firma.jks"
echo "   aemeath-firma-clave.txt"
echo "No se suben a GitHub. Si los pierdes, las nuevas versiones no podrán"
echo "instalarse encima de la anterior."
