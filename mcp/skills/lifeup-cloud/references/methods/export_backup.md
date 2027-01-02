# export_backup

Source: lifeup-wiki `docs/en/guide/api.md` (may lag).

**Method name:** export_backup

**Description:** Content Provider only. Each export creates a separate ZIP and grants read access to the actual caller. `callingPackage` cannot redirect access. Copy the file promptly.

`error_code=backup_failed` — Backup creation failed. No `backup_file_uri` is returned.

| Parameter      | Meaning        | Values          | Example | Required | Notes                                         |
| ------------- | -------------- | --------------- | ------- | -------- | --------------------------------------------- |
| withMedia     | Include media files | true or false | true    | No       | Whether to include media files (images, sound effects, etc.) in backup<br/>Defaults to true |
| includeAccountSensitiveInfo | Include sensitive account information | boolean | false | No | Default `true` |
| includeEmojiImages | Include emoji images | boolean | true | No | Default `false`, `withMedia=true` |

First check that `capabilities` in `/info` includes `backup.options`. Sensitive account information is included by default. To exclude it, explicitly pass lowercase `false` and verify the effective options in the response. Older versions may ignore new parameters. Disabling media also excludes emoji images.

`lifeup://api/export_backup?withMedia=true&includeAccountSensitiveInfo=false&includeEmojiImages=true`

**Response:**

| Field          | Type   | Description          | Example                                       |
| -------------- | ------ | -------------------- | --------------------------------------------- |
| backup_file_uri | Text | Backup file URI | content://net.sarasarasa.lifeup.provider/cache/LifeUpExport-123.zip |
| withMedia | boolean | Include media files | true |
| includeAccountSensitiveInfo | boolean | Include sensitive account information | false |
| includeEmojiImages | boolean | Include emoji images | true |

<br/>
