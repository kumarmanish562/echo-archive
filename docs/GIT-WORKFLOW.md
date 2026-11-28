# Git Workflow Strategy

## 1. Overview

This document defines the Git branching strategy and workflow for the EchoArchive project, following GitFlow with modifications for agile development.

## 2. Branch Structure

### Main Branches

| Branch | Purpose | Protection | Deployments |
|--------|---------|------------|-------------|
| `main` | Production-ready code | Protected | Production |
| `develop` | Integration branch (future) | Protected | Staging |

### Supporting Branches

| Branch Type | Naming Convention | Purpose | Lifecycle |
|-------------|-------------------|---------|----------|
| Feature | `feature/descriptive-name` | New features | Temporary |
| Hotfix | `hotfix/issue-description` | Production bugs | Temporary |
| Release | `release/vX.Y.Z` | Release preparation | Temporary |

## 3. Current Branch Status

### Active Branches

| Branch | Status | Purpose | Last Update |
|--------|--------|---------|-------------|
| `main` | Active | Production code | Current |
| `feature/planning` | Active | Product requirements & architecture | Complete |

## 4. Feature Branch Workflow

### 4.1 Creating a Feature Branch

```bash
# Ensure main is up to date
git checkout main
git pull origin main

# Create feature branch from main
git checkout -b feature/your-feature-name

# Push branch to remote
git push -u origin feature/your-feature-name
```

### 4.2 Feature Branch Naming

| Prefix | Use Case | Example |
|--------|----------|---------|
| `feature/` | New features | `feature/user-authentication` |
| `fix/` | Bug fixes | `fix/record-search-error` |
| `docs/` | Documentation | `docs/api-endpoints` |
| `refactor/` | Code refactoring | `refactor/database-queries` |
| `perf/` | Performance improvements | `perf/search-optimization` |

### 4.3 Feature Branch Guidelines

1. **Keep it focused**: One feature per branch
2. **Small and frequent commits**: Atomic changes
3. **Update regularly**: Rebase from main periodically
4. **Clear commit messages**: Follow conventional commits
5. **Add tests**: Unit and integration tests

## 5. Commit Message Convention

### Format

```
<type>(<scope>): <subject>

<body>

<footer>
```

### Types

| Type | Description | Example |
|------|-------------|---------|
| `feat` | New feature | `feat: add user authentication` |
| `fix` | Bug fix | `fix: resolve record search error` |
| `docs` | Documentation | `docs: add API specification` |
| `style` | Formatting | `style: format code according to style guide` |
| `refactor` | Code refactoring | `refactor: improve database queries` |
| `test` | Test changes | `test: add record creation tests` |
| `chore` | Maintenance | `chore: update dependencies` |

### Examples

```bash
git commit -m "feat(record): add record status workflow"

git commit -m "fix(api): resolve 404 error on record retrieval"

git commit -m "docs(architecture): update system architecture documentation"

git commit -m "refactor(database): optimize query performance"

git commit -m "test(collection): add collection CRUD tests"

git commit -m "chore(deps): update Spring Boot to 3.2.1"
```

## 6. Pull Request Workflow

### 6.1 Creating a Pull Request

```bash
# Push feature branch
git push origin feature/your-feature-name

# Create PR via GitHub UI or CLI
# Title: "feat: short feature description"
# Description: Detailed explanation of changes
```

### 6.2 PR Requirements

- [ ] All status checks pass
- [ ] Code review approved by at least 1 developer
- [ ] No merge conflicts
- [ ] Documentation updated
- [ ] Tests passing (if applicable)

### 6.3 PR Merge Strategy

**Strategy**: Squash merge

**Benefits**:
- Clean commit history
- Single commit per feature
- Easy to roll back
- Clear feature boundaries

### 6.4 Post-Merge Actions

```bash
# After PR is merged
git checkout main
git pull origin main

# Delete feature branch (optional)
git branch -d feature/your-feature-name
git push origin --delete feature/your-feature-name
```

## 7. Release Workflow

### 7.1 Creating a Release Branch

```bash
# From main
git checkout -b release/v1.0.0

# Update version numbers
# Update changelog
# Run tests
# Push release branch
git push -u origin release/v1.0.0
```

### 7.2 Release Process

1. Create release branch from main
2. Update version numbers
3. Run comprehensive tests
4. Code review
5. Merge to main
6. Create Git tag
7. Deploy to production

### 7.3 Versioning

| Format | Example | Use Case |
|--------|---------|----------|
| `vX.Y.Z` | `v1.0.0` | Major releases |
| `vX.Y.Z-beta.N` | `v1.0.0-beta.1` | Beta releases |
| `vX.Y.Z-rc.N` | `v1.0.0-rc.1` | Release candidates |

## 8. Hotfix Workflow

### 8.1 Creating a Hotfix

```bash
# From main
git checkout -b hotfix/critical-bug-fix

# Make changes
# Commit with hotfix prefix
git commit -m "fix: resolve critical production bug"

# Push and create PR
git push -u origin hotfix/critical-bug-fix
```

### 8.2 Hotfix Process

1. Create hotfix branch from main
2. Fix the critical issue
3. Code review (fast-tracked)
4. Merge to main
5. Create hotfix release
6. Deploy immediately

## 9. Git Workflow Diagram

```
┌─────────────────────────────────────────────────────────────────────┐
│                           Git Workflow                              │
├─────────────────────────────────────────────────────────────────────┤
│                                                                     │
│  feature/xxx ────> PR ──────┐                                       │
│                             │                                       │
│  feature/yyy ────> PR ──────┼──> PR ──────> main ──────────> prod   │
│                             │      │                                │
│  feature/zzz ────> PR ──────┘      │                                │
│                                    │                                │
│  hotfix/xxx ─────> PR ──────────────> tag/v1.0.1 ──────────> prod   │
│                                                                     │
└─────────────────────────────────────────────────────────────────────┘
```

## 10. Git Configuration

### 10.1 Recommended Settings

```bash
# Set default branch
git config --global init.defaultBranch main

# Configure pull strategy
git config --global pull.rebase true

# Set credential helper
git config --global credential.helper store

# Add aliases
git config --global alias.st status
git config --global alias.co checkout
git config --global alias.br branch
git config --global alias.ci commit
git config --global alias.lo log --oneline
```

### 10.2 VS Code Settings

```json
{
  "git.enableSmartCommit": true,
  "git.autofetch": true,
  "git.confirmSync": false,
  "git.defaultBranchName": "main"
}
```

## 11. Branch Protection Rules

### 11.1 Required Status Checks

- [ ] CI/CD Pipeline (Build)
- [ ] Unit Tests
- [ ] Integration Tests
- [ ] Code Coverage (> 80%)
- [ ] Security Scan

### 11.2 Required Reviews

- [ ] At least 1 approved review
- [ ] Reviewer must be from different team

### 11.3 Other Rules

- [ ] Allow force pushes: disabled
- [ ] Delete branches after merge: enabled
- [ ] Require linear history: enabled

## 12. Daily Workflow

### 12.1 Morning Routine

```bash
# Pull latest changes
git checkout main
git pull origin main

# Check for feature branches to update
git checkout feature/your-feature
git rebase main
```

### 12.2 End of Day

```bash
# Commit changes
git add .
git commit -m "feat: daily progress update"

# Push to feature branch
git push origin feature/your-feature
```

## 13. Troubleshooting

### 13.1 Merge Conflicts

```bash
# Resolve conflicts
git checkout feature/your-feature
git rebase main
# Fix conflicts
git add .
git rebase --continue
```

### 13.2 Reset to Last Commit

```bash
# Discard local changes
git checkout -- .
git clean -fd
```

### 13.3 Undo Last Commit

```bash
# Keep changes
git reset --soft HEAD~1

# Discard changes
git reset --hard HEAD~1
```

---

**Version**: 1.0  
**Last Updated**: December 28, 2026  
**Maintained By**: Development Team
