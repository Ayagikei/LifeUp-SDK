# feeling

Source: lifeup-wiki `docs/en/guide/api.md` (may lag).

**Method name:** feeling

**Description:** It is used to create or update records of feelings.

**Example:**

- Create a new record of feeling: [lifeup://api/feeling?content=Happy&time=1633036800000](lifeup://api/feeling?content=Happy&time=1633036800000)
- Update an existing record of feeling and mark it as a favorite: [lifeup://api/feeling?id=1&is_favorite=true](lifeup://api/feeling?id=1&is_favorite=true)
- Delete a feeling: [lifeup://api/feeling?id=1&delete=true](lifeup://api/feeling?id=1&delete=true)

| Parameter            | Meaning           | Type                               | Example           | Required | Notes                                                                                                                                                                                                                                        |
| -------------------- | ----------------- | ---------------------------------- | ----------------- | -------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| id                   | Feeling Record ID | Number greater than 0              | 1                 | No       | If provided, the method tries to update a specific record. Required when deleting.                                                                                                                                                           |
| content              | Content           | Any text                           | Happy             | No       | Used for creating a new record or updating the content of an existing one                                                                                                                                                                    |
| time | Timestamp | Unix (ms) | 1633036800000 | No | The time of the record, defaults to current time |
| is_favorite          | Favorite Flag     | true or false                      | true              | No       | Marks the record as a favorite or not                                                                                                                                                                                                        |
| delete               | Delete            | true or false                      | true              | No       | v1.105.1+. Soft-deletes the feeling the same way as the app (attachments are removed).                                                                                                                                                       |
| relate_type          | Relation Type     | Number between 0 and 3             | 1                 | No       | Specifies the type of relation associated with the record:<br/>0: Task<br/>1: Custom Achievement<br/>2: No relation<br/>3: Item usage                                                                                                        |
| relate_id | Related ID | ≥ 0 | 2 | No | `relate_type=2` → `0` |
| usage_count | Usage count | ≥ 1 | 1 | No | Only valid when relate_type is 3 (Item usage), records the usage count of the item. |
| image_uris           | Image URIs        | List of URI strings                |                   | No       | Supports local file URIs (file://) or remote web images (http/https). Supports arrays (e.g., &image_uris=uri1&image_uris=uri2). |
| image_uris_update_mode | Update Mode       | append or REPLACE | REPLACE           | No       | Only valid when updating an existing record and providing image_uris.<br/>append: Appends to existing images.<br/>REPLACE: Replaces existing images (default).                                                               |
| expected_update_time | Last update | Unix (ms) | 1633036800000 | No | `/feelings` → `updateTime` |
| expected_revision | Content and relation revision | Text | r1 | No | `/feelings` → `revision` |
| expected_image_revision | Attachment list revision | Text | r2 | No | `/feelings` → `imageRevision` |
| remove_image_uris | Remove images | URI | content://… | No | `/feelings` → `attachments` |

First check that `capabilities` in `/info` includes `feeling.edit_fields`. Create, update and delete return `id`. Changing `relate_type` requires `relate_id`. Unlink with `relate_type=2&relate_id=0`. For item usage, use the shop item ID. `type` → `relate_type`, `relateId` → `relate_id`, `usageCount` → `usage_count`.

For updates or deletions, supply `id` and the values to check from `/feelings`. Timestamps may stay unchanged. Content and attachments have independent revisions. If any check fails, reread before retrying. `error_code=invalid_parameter`, `error_message` → `feeling_revision_conflict`.

First check that `capabilities` in `/info` includes `feeling.image_patch`. URL-encode each URI from `attachments` and repeat the parameter once per occurrence to remove. You can combine removal with `append` but not replacement.

Use lowercase `image_uris_update_mode=append` for compatibility with older versions. With `image_uris`, specifying `REPLACE` or omitting the mode replaces the images. Newer versions reject unknown modes. If a revision-checked deletion fails to save (`database_error`), the entry and images remain intact. Successful deletion preserves images used by other entries.

`image_uris=…&image_uris_update_mode=unknown` → `invalid_parameter`

`lifeup://api/feeling?id=1&relate_type=3&relate_id=42&usage_count=1&expected_revision=r1`

`lifeup://api/feeling?id=1&expected_image_revision=r2&remove_image_uris=content%3A%2F%2Fexample.org%2Fimages%2F7`

<br/>
