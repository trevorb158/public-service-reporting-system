# Local HTTPS for a phone

This setup is intended for a trusted local network. Browser device location
requires a secure context and permission. HTTPS also protects credentials and
report data in transit. Photo GPS is available only when the selected file
contains location metadata.

## Create the certificates

Find the PC's LAN address with `hostname -I`. For 192.168.0.47, run

```bash
bash scripts/local-https.sh setup 192.168.0.47
```

The script creates a private development CA and a server certificate covering
localhost and that IP. Files live in ~/.local/share/psr-local-https by default.
Keep ca.key and server.key private. Never share them, commit them or install
them on the phone. Only psr-local-ca.cer is intended for installation as a
trusted CA on your own phone. Trusting a CA allows it to authenticate sites,
so remove it from the phone when you no longer need this setup.

Transfer psr-local-ca.cer to the phone using a trusted method such as USB.
On Samsung, search Settings for “Install a certificate” and choose the CA
certificate option. Android may require a screen lock. Menu names vary by
Android version. Verify the certificate fingerprint on the PC before trusting
it if the transfer method is not trusted. Chrome generally uses Android's
installed user CA certificates. Do not bypass a browser certificate warning.

## Start

Stop the existing frontend and backend with Ctrl+C. From the repository root,
start the backend in one terminal

```bash
PSR_DEV_ALLOWED_ORIGINS=http://localhost:4200,https://localhost:4200,https://192.168.0.47:4200 bash backend/quickstart.sh
```

Start the frontend in another terminal

```bash
bash scripts/local-https.sh serve
```

Open https://192.168.0.47:4200 on the phone. Sign in, open a new report, tap
Use device location and grant browser location permission. Check the returned
coordinates and confirm them before submitting. Use the same Wi-Fi network.

If the LAN IP changes, run setup again with the new address and update the
backend's allowed HTTPS origin. The existing CA is reused. Restart both
processes. If the CA expires, create a new CA in a new PSR_HTTPS_DIR and
install its public certificate on the phone.

Keep port 4200 restricted to your trusted local network. The backend proxy
continues to use localhost:8080 on the PC. Do not forward either port to the
internet. The normal HTTP startup remains available for localhost development.
