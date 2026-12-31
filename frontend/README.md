# mini-hie frontend

The web client for [mini-hie](../README.md), the Mini Health Information
Exchange. It's a separate project that talks to the Spring Boot API over
HTTP, the same way any other client would.

React 19, TypeScript and Vite, with IBM's
[Carbon Design System](https://carbondesignsystem.com/) (the design
system OpenMRS 3 uses) and React Router.

## Run it

The API needs to be running first (see the root README). Then:

```bash
npm install
npm run dev
```

The app is served at http://localhost:5173 and calls the API at
`http://localhost:8080`. To point it somewhere else, create `.env.local`:

```
VITE_API_BASE_URL=http://localhost:8090
```

Other scripts:

| Command | What it does |
|---|---|
| `npm run build` | Type-check and build static files into `dist/` |
| `npm run preview` | Serve the production build locally |
| `npm run lint` | Lint with oxlint |

In Docker Compose the app is built by `Dockerfile` and served by nginx
(`nginx.conf`), with the API address passed in as a build argument.

## Layout

```
src/
├── api/
│   ├── client.ts        typed fetch wrapper, one function per endpoint
│   ├── types.ts         hand-written mirrors of the backend DTOs
│   └── useClinics.ts    clinic list for pickers and readable names
├── auth/AuthContext.tsx JWT session (kept in localStorage)
├── components/          layout, route guard, visit card, code picker,
│                        consent panel, visit and contact forms
└── pages/               one file per screen
```

## Screens by role

| Screen | Clinician | Records officer | Admin |
|---|---|---|---|
| Patients, register patient, patient record | yes | yes | yes |
| Record visits, diagnoses, lab orders and results | own clinic | | |
| Grant and revoke consent, edit contact details | own patients | yes (consent) | |
| Match review, reports, sync conflicts, audit log | | yes | yes |
| User accounts | | | yes |

The backend enforces every one of these rules on its own; the UI only
hides actions a user isn't allowed to take.
