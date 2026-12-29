/**
 * Peer (phone app) identity for Huawei Wear Engine P2P.
 *
 * phonePackage is final: com.awd.wristroute.
 *
 * phoneFingerprint MUST be the SHA-256 signing fingerprint of the phone
 * APK. It is intentionally EMPTY until a signing certificate is configured
 * (debug and release fingerprints differ; register both in AppGallery
 * Connect). While empty, the watch app skips Wear Engine setup and shows
 * an honest "waiting" state instead of pretending to connect.
 * Never commit a guessed value.
 */
export const PEER_CONFIG = {
  phonePackage: 'com.awd.wristroute',
  phoneFingerprint: '',
};
