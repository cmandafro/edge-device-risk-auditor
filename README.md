# Edge Device Risk Auditor

A desktop tool that audits Cisco IOS and IOS XE routers and switches for end-of-support hardware and insecure configuration, then ranks every device by risk so a small business knows what to fix or replace first.

The auditor logs in over SSH, runs four read-only `show` commands, and never changes a device or stores its configuration.

## What it checks

| Check | Severity |
|---|---|
| VTY lines accept SSH only | Critical |
| SSH version 2 enforced | High |
| Enable secret used instead of enable password | High |
| HTTP server disabled | High |
| No default or read-write SNMP communities | High |
| Password encryption enabled | Medium |
| VTY access restricted by ACL | Medium |
| Idle sessions time out | Low |
| Remote logging configured | Low |
| CDP disabled globally | Low |
| Hardware supported by Cisco (end-of-life milestones) | Low to Critical |

Each device gets a 0 to 100 risk score and a grade from A to F. Every failed check comes with the IOS commands that fix it, and results can be exported as a CSV fix plan.

## Requirements

- JDK 25
- macOS, Windows, or Linux (tested on macOS on Apple silicon)
- SSH access to each device with an account at privilege 15

Gradle is included through the wrapper, so no separate install is needed.

## Run

```
./gradlew run
```

Run the 60 unit and integration tests with:

```
./gradlew test
```

## First-time setup

1. **Add device logins.** The first launch creates `~/.edra/credentials.properties` with owner-only permissions. Add one username and password per credential name, then restart the auditor:

   ```
   lab.username=auditor
   lab.password=your-password
   ```

   Use the same credential name (`lab` here) when adding a device. Passwords are never saved in the scan database.

2. **Save each device's host key.** The auditor refuses to send a password to a device whose SSH key it does not already know. Log in once from a terminal and answer `yes`:

   ```
   ssh auditor@192.168.10.3
   ```

   Older IOS releases offer only SHA-1 key exchange, which current OpenSSH refuses by default. For those devices, use:

   ```
   ssh -o KexAlgorithms=+diffie-hellman-group14-sha1 -o HostKeyAlgorithms=+ssh-rsa auditor@192.168.10.3
   ```

3. **macOS only: allow Local Network access.** In System Settings, open Privacy & Security, then Local Network, and turn it on for the terminal or IDE that starts the auditor. Without it, connections fail with `No route to host`.

## Project structure

```
src/main/java/dev/chernet/edra/
  presentation/    JavaFX screens (dashboard, devices, findings, history)
  service/         Scan coordination, SSH collection, retries, risk scoring
  domain/          Device model, configuration parser, rules, end-of-life matching
  infrastructure/  Credentials, end-of-life data, SQLite storage, CSV export
src/main/resources/
  eol.json         Cisco end-of-life milestones by model
src/test/java/     JUnit tests for every class with logic
```

## Security notes

- Only `show version`, `show inventory`, `show running-config`, and `show ip interface brief` are sent.
- Host keys are checked against `~/.ssh/known_hosts` before any password is sent.
- Running configurations stay in memory and are never written to disk.
- Local data lives in `~/.edra/`, outside the project folder, and `.gitignore` also excludes `*.db` and `credentials.properties`.

## Status

Version 1.0.0. Planned next: checks for software version and SSH algorithms, comparing two scans, and storing credentials in the operating system's keychain.
