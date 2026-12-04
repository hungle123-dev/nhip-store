# Frontend: NHỊP storefront

Next.js 16 (App Router, Cache Components), React 19, Tailwind 4. Conventions live in
[docs/engineering/coding-conventions.md](../docs/engineering/coding-conventions.md).

```bash
pnpm install
pnpm dev          # http://localhost:3000, /api is proxied to API_ORIGIN (default http://localhost:8080)
pnpm lint && pnpm typecheck && pnpm test && pnpm build
```

| Variable     | Default                 | Purpose                                       |
| ------------ | ----------------------- | --------------------------------------------- |
| `API_ORIGIN` | `http://localhost:8080` | Backend origin used by the rewrite and by SSR |
