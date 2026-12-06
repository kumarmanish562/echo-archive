# Community Permissions (`V27__add_community_permissions.sql`)

Reuses core IAM `roles`, `permissions`, `role_permissions`, `organization_memberships`, and `collection_permissions`:
- `community.discussion.read`, `community.discussion.create`, `community.discussion.update_own`, `community.discussion.delete_own`
- `community.annotation.create`, `community.annotation.update_own`
- `community.contribution.create`, `community.contribution.withdraw_own`, `community.contribution.review`
- `community.moderation.report`, `community.moderation.review`, `community.moderation.action`
- `community.organization.manage`

Membership and permissions in Organization A never grant access to private Organization B discussions, contributions, or review queues.
