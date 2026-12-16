const repository = 'https://github.com/brnocorreia/dontcallme';

/**
 * A partir da primeira release com o dontcallme.apk, trocar por
 * `${repository}/releases/latest/download/dontcallme.apk`, que aponta sempre para a mais recente.
 */
const apk = `${repository}/releases/download/v0.2.0/dontcallme-0.2.0.apk`;

export const release = {
  apk,
  repository,
  issues: `${repository}/issues/new`,
  manifest: `${repository}/blob/main/app/src/main/AndroidManifest.xml`,
  install: `${repository}#instalar`,
};
