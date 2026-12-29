# Backup export and import

Source: https://docs.lifeupapp.fun/en/#/guide/api-reference?id=files-backup

Help topic: `query/files-backup`

## Backup export and import :id=files-backup

### GET /data/export :id=files-export

Triggers backup creation through the provider. Optional query `withMedia` defaults to `true`; when present, case-insensitive `true` means true and any other value means false. Returns the converted provider Bundle, currently containing `backup_file_uri`; use `/files/{url}` to download that URI. This endpoint creates an export even though its HTTP method is GET. Provider API status/error fields can also be present and must be checked. An empty `backup_file_uri` indicates export did not produce a usable file. A null result becomes an error.

`backup.options` — Defaults → `withMedia=true`, `includeAccountSensitiveInfo=true`, `includeEmojiImages=false`. Both new options require lowercase booleans or return HTTP 400. On older versions omit both and keep legacy defaults. Do not assume sensitive data is removed. If either is explicit, Cloud requires phone support and verifies all three effective values. Missing or mismatched confirmations fail. Disabling media excludes emoji images.

```text
GET /data/export?withMedia=true&includeAccountSensitiveInfo=false&includeEmojiImages=true
```

```json
{"code":200,"message":"success","data":{"withMedia":true,"includeAccountSensitiveInfo":false,"includeEmojiImages":true,"backup_file_uri":"content://example.provider/cache/LifeUpExport-123.zip","api_result":true}}
```

### POST /data/import :id=files-import

Send a file as `multipart/form-data`. Cloud keeps the last file, ignores other fields and stores each upload separately. Databases keep their `.db` extension (`import-*.db`). Archives use `.lfbak` (`import-*.lfbak`).

Use `.lfbak` by default. Check `backup.import_legacy` in `/info` before offering older `.db` or `.zip` backups. Keep LifeUp Cloud in the foreground. HTTP 200 with `code=200` means Cloud asked Android to open the file. Review the prompt and confirm the restore on the phone. HTTP 422 means Cloud could not open the file in LifeUp. A request with no file part returns `No file received`.

```bash
curl -X POST "$BASE/data/import" -F 'file=@backup.lfbak'
```

```json
{"code":200,"message":"success","data":"File uploaded and BackupActivity launched"}
```
