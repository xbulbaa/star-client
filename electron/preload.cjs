const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('singularityDesktop', {
  isDesktop: true,
  restoreSession: () => ipcRenderer.invoke('singularity:restore-session'),
  loadState: () => ipcRenderer.invoke('singularity:load-state'),
  saveState: (state) => ipcRenderer.invoke('singularity:save-state', state),
  loginMicrosoft: () => ipcRenderer.invoke('singularity:login-microsoft'),
  logout: () => ipcRenderer.invoke('singularity:logout'),
  openModsFolder: (gameDir, version, loader, profileId) =>
    ipcRenderer.invoke('singularity:open-mods-folder', { gameDir, version, loader, profileId }),
  stopMinecraft: () => ipcRenderer.invoke('singularity:stop-minecraft'),
  launchMinecraft: (payload) => ipcRenderer.invoke('singularity:launch-minecraft', payload),
  checkModUpdates: (payload) => ipcRenderer.invoke('singularity:check-mod-updates', payload),
  onModsUpdated: (cb) => {
    const listener = (_e, data) => cb(data);
    ipcRenderer.on('singularity:mods-updated', listener);
    return () => ipcRenderer.removeListener('singularity:mods-updated', listener);
  },
  onProgress: (cb) => {
    const listener = (_e, data) => cb(data);
    ipcRenderer.on('singularity:progress', listener);
    return () => ipcRenderer.removeListener('singularity:progress', listener);
  },
  onLog: (cb) => {
    const listener = (_e, data) => cb(data);
    ipcRenderer.on('singularity:log', listener);
    return () => ipcRenderer.removeListener('singularity:log', listener);
  },
});
