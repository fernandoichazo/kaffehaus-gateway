# kaffehaus-gateway

Client gateway: punto de entrada unico (enrutamiento, CORS, validacion JWT, salud agregada, reparto de la siembra). Spring Boot + Spring Cloud Gateway Server Web MVC.

- Puerto: 8081 (unico puerto publicado al host)
- Paquete raiz: `com.maestria.kaffehaus.gateway`
- Definicion: `../planificacion.md` seccion 8
- Avance: `../pendientes.md`
- Carpeta autosuficiente (D-17): `pom.xml` sin padre comun, `mvnw`, `Dockerfile`, `docker-compose.yaml`, `.env` (plantilla `.env.template`)

## Destinos

| Variable | En el host (`.env`) | En Docker (`docker-compose.yaml`) |
|---|---|---|
| `IDENTIDAD_URL` | `http://localhost:8082` | `http://kaffehaus-identidad:8082` (`DOCKER_IDENTIDAD_URL`) |
| `INVENTARIO_URL` | `http://localhost:8083` | `http://kaffehaus-inventario:8083` (`DOCKER_INVENTARIO_URL`) |
| `VENTAS_URL` | `http://localhost:8084` | `http://kaffehaus-ventas:8084` (`DOCKER_VENTAS_URL`) |

## Comandos (desde esta carpeta)

```bash
./mvnw test                     # 23 pruebas con servicios falsos
./mvnw spring-boot:run          # puerto 8081, lee .env
docker compose up -d --build    # en contenedor, en la red kaffehaus-red (antes: Kafka levantado)
```

## CI (GitHub Actions)

Este servicio vive en su propio repositorio con tres ramas: `feature/*` -> `develop` -> `production`.

| Rama | Que corre | Resultado |
|---|---|---|
| `feature/*` (push) | `ci.yml` | Pruebas, imagen, escaneo |
| PR a `develop` (squash) o a `production` (merge commit) | `ci.yml`, `codeql.yml` | Verificaciones obligatorias para fusionar |

`ci.yml`:

- `Politica de ramas`: a `develop` solo entran `feature/*` (y `dependabot/*`); a `production` solo `develop`.
- `Pruebas`: `./mvnw verify`, resumen en la ejecucion y reportes de surefire como artefacto.
- `Imagen Docker`: hadolint, construccion con cache de BuildKit y Trivy (falla con CRITICAL o HIGH que tengan arreglo).
- `Seguridad`: Trivy sobre dependencias y secretos del repositorio.
- `Revision de dependencias` (pull requests): bloquea dependencias nuevas con vulnerabilidades altas.

El despliegue continuo (CD) queda pendiente; por ahora solo corre la integracion continua.

`codeql.yml` analiza Java y los propios workflows en cada pull request, en `develop`, en `production` y cada lunes.
`dependabot.yml` propone cada semana, contra `develop`, actualizaciones de Maven, de la imagen base y de las acciones (fijadas por SHA).

### Puesta en marcha

1. Crear el repositorio con el contenido de esta carpeta y ejecutar
   `.github/scripts/configurar-repositorio.sh <dueno>/kaffehaus-gateway` (requiere `gh` autenticado y `jq`). Crea
   `develop` y `production`, deja `develop` por defecto, protege ambas ramas (`Politica de ramas`, `Pruebas`, `Imagen Docker` y `Seguridad` obligatorias;
   squash en `develop`, merge commit en `production`). `APROBACIONES_DEVELOP` y `APROBACIONES_PRODUCTION` cambian las revisiones
   exigidas (0 por defecto).

En repositorios privados, CodeQL y la revision de dependencias necesitan GitHub Advanced Security; por eso no forman parte de las verificaciones obligatorias.
