# Patch Manager (Spring Boot)

Patch Manager provides a Spring Boot backend and web UI for grouping SVN commits into patch versions. It also ships a TortoiseSVN hook script that enforces a `Patch: x.y.z` line in commit messages and blocks commits if the backend is unreachable.

## Local setup

### Prerequisites
- Java 17+
- Maven 3.9+

### Run the backend

```bash
mvn spring-boot:run
```

The service listens on `http://localhost:8000` by default and persists data to `./data/changelog.mv.db`.

### Web UI

Open `http://localhost:8000` to create patches and move commits between patches. The commit summary page is available at `http://localhost:8000/commits/summary` and renders all commits on a single page (no pagination).

## API

- `POST /api/patches` — Create a patch version.
- `GET /api/patches` — List patch versions.
- `POST /api/commits` — Add a commit to the changelog. Supports `patchId` or `patchName`.
- `PUT /api/commits/{id}/move` — Move a commit to a different patch.
- `GET /commits/summary` — Render the full commit summary page.

## TortoiseSVN hook

1. Copy `tools/tortoise_svn_hook.py` onto Windows machines running TortoiseSVN.
2. In TortoiseSVN, open **Settings → Hook Scripts**.
3. Add a **Check-Commit** hook pointing to:

   ```
   python.exe C:\path\to\tortoise_svn_hook.py --check "%1" "http://backend-host:8000"
   ```

   This disables the Commit button unless the message includes `Patch: x.y.z` and the backend is reachable.

4. Add a **Start-Commit** hook pointing to:

   ```
   python.exe C:\path\to\tortoise_svn_hook.py --commit "%1" "%2" "%3" "http://backend-host:8000"
   ```

   - `%1` is the commit message file path.
   - `%2` is the author.
   - `%3` is the commit number or revision.

The hook blocks the commit if the message does not include a line like `Patch: 1.2.3` **or** if the backend cannot be reached. When the commit is valid and the backend is reachable, the hook posts it to the backend and ensures the patch exists.
