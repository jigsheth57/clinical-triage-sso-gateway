# clinical-triage-sso-gateway

Single sign-on front door for the clinical triage system. It is the **only publicly routed app**: it authenticates users with the Tanzu `p-identity` service (OIDC against the platform UAA) and then reverse-proxies every authenticated request to `clinical-triage-ui` over C2C.

## Behavior

- All paths require login except `/actuator/health`; `oauth2Login` redirects unauthenticated browsers to the SSO page
- Catch-all proxy to `${ui.upstream-url}` (180 s read timeout, longer than the router limit)
- Client registration is read from the `clinical-sso` service binding (`client_id`, `client_secret`, `auth_domain`)
- Users are those in the platform's UAA user store

## Stack

Spring Boot 4.1.x, Spring Security OAuth2 client, Spring Web `RestClient`, Java 17.

## Architecture

This service is one component of the **Multi-Agent Clinical Triage System**. The full application and platform-stack diagrams live in the Clinical Triage UI repo:

- [`architecture.html`](https://github.com/jigsheth57/clinical-triage-ui/blob/main/public/architecture.html) — app/service diagram, Tanzu Platform on VCF stack, request flow (also served by the UI at `/architecture.html`)
- [`deployment-guide.html`](https://github.com/jigsheth57/clinical-triage-ui/blob/main/public/deployment-guide.html) — ordered, step-by-step deployment of all components (also served at `/deployment-guide.html`)

```
Browser ─SSO─> clinical-triage-sso-gateway ─> clinical-triage-ui ─> triage-orchestrator-agent
                (p-identity)                    (React + nginx)       │ A2A (JSON-RPC)
                                                                      v
                                                               pharmacist-agent ─MCP─> mcp-gateway ─> ehr-mcp-server ─> Postgres
                                                                      │
                                                               clinical-llm (ai-models, OpenAI-compatible)
```

The pharmacist reaches EHR tools only via the MCP Gateway (no direct network policy to ehr-mcp). All service-to-service traffic uses internal `*.apps.internal` routes (container-to-container), each hop allowed by an explicit `cf add-network-policy`. Only the SSO gateway has a public route.

**Role here:** edge/authentication tier. Public route `clinical-triage.apps.west.tnz-field-epc.lvn.broadcom.net`; upstream `clinical-triage-ui.apps.internal`.

## Deploy to Tanzu Platform (Cloud Foundry)

```bash
mvn clean package -DskipTests
cf push        # manifest.yaml creates/binds clinical-sso (p-identity) with redirect URIs
cf add-network-policy clinical-triage-sso-gateway clinical-triage-ui --protocol tcp --port 8080
```
