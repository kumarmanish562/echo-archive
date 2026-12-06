# Contributing to EchoArchive

Thank you for your interest in contributing to EchoArchive! This document provides guidelines for contributing to the project.

## Code of Conduct

- Be respectful and inclusive
- Accept constructive criticism
- Focus on what is best for the community

## How to Contribute

### Reporting Bugs

1. Check if the bug has already been reported
2. Include steps to reproduce
3. Include expected and actual behavior
4. Include environment details (OS, versions)

### Suggesting Features

1. Check existing feature requests
2. Provide clear description
3. Explain the use case
4. Consider breaking changes

### Pull Requests

1. Fork the repository
2. Create a feature branch
3. Follow the coding standards
4. Add tests for new features
5. Update documentation
6. Ensure CI passes

## Development Workflow

```
feature/*  ──▶  dev  ──▶  main (default)  ──▶  prod
```

- `main` — Default integration-verified branch (PR target for stable releases)
- `dev` — Active development branch (`feature/*` branches merge here first)
- `prod` — Production release branch (promotes vetted `main` builds)
- `feature/*` — Short-lived feature and bugfix branches (e.g., `feature/search-filters`)

## Coding Standards

### Java
- Follow Google Java Style Guide
- Use 4-space indentation
- Max line length: 120 characters
- Write Javadoc for public APIs

### TypeScript/JavaScript
- Follow ESLint rules
- Use 2-space indentation
- Max line length: 100 characters
- Write JSDoc for functions

### Commit Messages

```
type(scope): subject

body

footer
```

Types: `feat`, `fix`, `docs`, `style`, `refactor`, `test`, `chore`

## Security

- Never commit secrets or credentials
- Report security issues privately
- Run security scans before merging

## Questions?

Open an issue or contact the maintainers.