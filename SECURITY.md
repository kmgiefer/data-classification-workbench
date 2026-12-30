# Security

## Reporting a problem

Please use **Report a vulnerability** on this repository's Security tab, so the report stays private.
Do not open a public issue. This is a personal project, so replies may take a few days.

Only the latest version on `main` is supported.

## What to expect

This is a demonstration that runs on one computer. It has no login, so anyone who can reach it can
read and change everything in it.

- It accepts connections from the computer it runs on only. Do not publish its ports or host it. On
  Linux this needs Docker Engine 28 or later, because older versions can expose local ports to the
  network.
- It refuses unknown host names, and changes sent by other websites.
- It stores up to 5 sample values per column, unmasked. Do not upload real personal data.
- Uploaded files are not kept, and their contents are not written to the logs.

The lack of a login and of masking are known limits, not vulnerabilities. A way around one of the
protections above is worth reporting.
