# Public announcements

Sign in as a system administrator and open **Matangazo kutoka mamlaka husika**. Choose a service authority, enter the title and text, select photos, and provide the photographer credit and license. Add the HTTPS source page when available. Review the thumbnails before publishing. Visitors see published announcements in the login carousel.

Each upload accepts 1 to 10 JPEG or PNG photos, up to 10 MiB each. Use **Add photos** on an existing announcement to upload more batches. The same credit and license apply to each batch. The list is paginated and administrators can hide or republish entries.

## Local files

Select downloaded files directly from your Downloads folder in the upload form. The backend validates and re-encodes them, then saves them under generated names in `~/.local/share/public-service-reporting-system/announcements/`. The database stores the association between each photo and its announcement. Copying files into this directory manually does not publish them.

Set `PSR_ANNOUNCEMENT_STORAGE_DIR` before starting the backend to use another private directory. Keep a backup of both this directory and the database. Resident report photos use separate storage.

The bundled example photos live in `frontend/public/preview/` and are shown when there are no published announcements. Their credits are in that directory. Adding a file there alone does not add a carousel entry.
