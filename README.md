# AMRIT - Consent Service
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](https://www.gnu.org/licenses/gpl-3.0)

Consent-API is the AMRIT consent manager for the Digital Personal Data Protection Act, 2023 (DPDPA). It is the only
AMRIT service that stores or decides consent: what a patient was told (the notice), what they agreed to per purpose,
how it was captured and proved, and every later change (preference, withdrawal, re-consent). It serves every AMRIT
service line (HWC, TM, MMU and FLW).

### Primary Features
* Consent notices in multiple languages (central and project-specific)
* OTP verification for the patient or guardian
* Consent capture with proof (recording or signed-form photo, encrypted at rest)
* Accept or Decline per purpose, with an SMS carrying the Consent ID
* Preference centre: current consents, history and pending actions
* Consent withdrawal with a reason
* Time-limited doctor access grants approved by the patient
* Consent message authoring and publishing for Admins
* Legacy consent upload
* Hash-chained audit log of every consent change and read
* Offline support through the AMRIT van sync and the FLW mobile app sync

## Environment and Setup
For setting up the development environment, please refer to the [Developer Guide](https://piramal-swasthya.gitbook.io/amrit/developer-guide/development-environment-setup) .
Prerequisites
* JDK 17
* Maven
* Springboot V3
* MySQL 8
* Redis

```bash
cp src/main/environment/common_example.properties src/main/environment/common_local.properties
mvn clean install -DENV_VAR=local
mvn spring-boot:run -DENV_VAR=local
```

## API Guide
Detailed information on API endpoints can be found in the [API Guide](https://piramal-swasthya.gitbook.io/amrit/architecture/api-guide).

## Setting Up Commit Hooks
Enable git hooks (run once after cloning):
   - Run the command `git config core.hooksPath .git-hooks`.

## Usage
All features have been exposed as REST endpoints. Refer to the SWAGGER API specification for details.

## Filing Issues

If you encounter any issues, bugs, or have feature requests, please file them in the [main AMRIT repository](https://github.com/PSMRI/AMRIT/issues). Centralizing all feedback helps us streamline improvements and address concerns efficiently.

## Join Our Community

We’d love to have you join our community discussions and get real-time support!
Join our [Discord server](https://discord.gg/FVQWsf5ENS) to connect with contributors, ask questions, and stay updated.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) and the [Code of Conduct](CODE_OF_CONDUCT.md).

## License

GNU General Public License v3.0. See [COPYING](COPYING).
