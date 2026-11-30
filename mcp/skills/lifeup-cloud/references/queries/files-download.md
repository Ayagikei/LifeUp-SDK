# Read and upload files

Source: https://docs.lifeupapp.fun/en/#/guide/api-reference?id=files-download

Help topic: `query/files-download`

## Read and upload files :id=files-download

### GET /files/{url} :id=files-get

URL-encode the complete readable URI as one path segment. This reads bytes through Android's content resolver, typically for icons, feeling attachments, backup exports, or uploaded files. The route opens and probes the stream before sending HTTP 200 headers. Successful responses return raw file bytes rather than a JSON envelope, without specifying a filename (content type follows the resolver when available). Files up to 4 MiB are buffered inline with a fixed `Content-Length`, strong SHA-256 `ETag`, and `Cache-Control: private, no-cache` (supporting `If-None-Match` → `304` and `If-Match` → `412`); larger files stream chunked without `ETag`. A missing or null resolver stream (`FileNotFoundException` or null) returns HTTP `404` with a JSON error envelope (`code=404`, `File not found`); permission denial (`SecurityException`) returns HTTP `403` (`code=403`); other open/probe errors before headers use the global HTTP `500` JSON handler. A blank matched parameter returns a JSON error envelope (`url is required`).

```bash
curl "$BASE/files/content%3A%2F%2Fexample.provider%2Fimages%2F1" -o image.bin
```

### POST /files/upload :id=files-upload

Send `multipart/form-data`. Every file part is accepted regardless of field name; nonfile form parts are ignored. Each original filename is used for a cache file; without one Cloud chooses `uploaded_image_<time>.jpg`. Returns an array of readable content URI strings. Uploading supplies a file URI for later API calls; it does not attach it to an item or task automatically. No files returns an error envelope with `No files received`.

```bash
curl -X POST "$BASE/files/upload" -F 'file=@image.png'
```

```json
{"code":200,"message":"success","data":["content://example.fileprovider/cache/image.png"]}
```
