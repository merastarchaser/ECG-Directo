# Contribuir a ECG Directo

[Volver al proyecto](README.md)

## Cambios mediante PR

`main` contiene la versión compartida del proyecto. Trabaja en una rama o un fork y abre un pull request. Usa nombres como `codex/mejora-descripcion` para las ramas creadas con Codex.

Para modificar `main` se exige un PR, al menos una aprobación del propietario definido en `.github/CODEOWNERS`, resolución de conversaciones y CI vigente. La aprobación anterior se invalida si se modifica el contenido revisado. Las reglas bloquean force push y borrado de la rama principal y se aplican también a los administradores. El propietario conserva la capacidad administrativa de cambiar las reglas del repositorio.

**GitHub impide aprobar un PR propio.** Si @merastarchaser es el único code owner, un PR abierto desde su propia cuenta no puede obtener la aprobación de code owner exigida. Para que el propietario revise y apruebe, abre el PR desde una cuenta colaboradora, un fork de otra persona o una integración con identidad distinta. Una sesión de Codex autenticada como el propietario comparte esa limitación.

La primera importación crea `main` en el repositorio vacío. Las protecciones se habilitan inmediatamente después del primer commit y rigen las modificaciones posteriores.

## Comprobaciones requeridas

| Check | Qué verifica |
| --- | --- |
| Android verification | Gradle Wrapper, tests unitarios, Android Lint y compilación de debug, release y pruebas de capturas. |
| Documentation verification | Enlaces locales y presencia de las capturas PNG documentadas. |

Los workflows se ejecutan en PR dirigidos a `main`, en pushes a `main` y manualmente. Los PR se verifican con permisos de lectura y sin secretos de firma. Los artefactos CI de release están sin firmar y sirven al mantenedor para preparar una publicación.

## Entorno local

```sh
./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease
python3 scripts/check_docs.py
```

Consulta [desarrollo y releases](docs/DEVELOPMENT.md) para los requisitos exactos, las capturas y la firma.

## Revisión

Describe el problema, el comportamiento esperado y cómo comprobaste la solución. Añade capturas sintéticas si cambias la interfaz. Mantén la compatibilidad con los registros existentes y el envío diferido de Wear OS. Las modificaciones del algoritmo deben incluir pruebas de rechazo de señales inválidas y explicar sus límites.

Comparte por separado cualquier hallazgo que afecte credenciales, integridad o privacidad usando los canales de contacto del propietario. Evita subir registros personales, volcados privados o claves de firma a incidencias o PR públicos.

## Licencia

Las contribuciones al proyecto se publican bajo la [licencia MIT](LICENSE).
