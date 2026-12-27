import zipfile, os, glob, sys, shutil, struct
sys.path.insert(0,'/tmp/wapbuild')
EMO='/tmp/emoji_src/EmojiViewer-source/res'
VER="2.6.0"
def manifest(cldc='CLDC-1.0'):
    return ("Manifest-Version: 1.0\nMIDlet-Name: MSV store\nMIDlet-Version: %s\nMIDlet-Vendor: MSV\nMIDlet-1: MSV store, /icon.png, StoreMIDlet\nMIDlet-Icon: /icon.png\nMIDlet-Description: MSV store - kho ung dung va game cho may doi cu\nMicroEdition-Configuration: %s\nMicroEdition-Profile: MIDP-2.0\n" % (VER, cldc)).replace('\n','\r\n')
def res(z):
    z.write('res/icon_q.png','icon.png'); z.write('res/logo_q.png','logo.png')
    for n in ['e.dat','n_vi.dat','n_en.dat']: z.write(EMO+'/'+n,n)
    for f in sorted(glob.glob(EMO+'/s/*.png')): z.write(f,'s/'+os.path.basename(f))
    z.write(EMO+'/CREDITS.txt','CREDITS.txt'); z.write(EMO+'/LICENSE-twemoji.txt','LICENSE-twemoji.txt'); z.write(EMO+'/LICENSE-noto.txt','LICENSE-noto.txt')
def build(name, classes, backup=False):
    os.makedirs('out2', exist_ok=True)
    p='out2/%s.jar'%name
    z=zipfile.ZipFile(p,'w',zipfile.ZIP_DEFLATED); z.writestr('META-INF/MANIFEST.MF', manifest())
    for f in sorted(classes): z.writestr(os.path.basename(f) if not f.startswith('FIX:') else f[4:], open(f,'rb').read() if not f.startswith('FIX:') else b'')
    res(z); z.close()
    sz=os.path.getsize(p)
    open('out2/%s.jad'%name,'w').write(manifest().replace('\r\n','\n')+"MIDlet-Jar-URL: %s.jar\nMIDlet-Jar-Size: %d\n"%(name,sz))
    return sz
print('main', build('MSVstore', glob.glob('pg2/pre/*.class')))
# backup: class 45.3 (khong preverify) - dung ham fix cu
src=open('package.py').read().split("os.makedirs('out'")[0]
ns={}; exec(src, ns)
tmp='pg2/old45'; shutil.rmtree(tmp, ignore_errors=True); os.makedirs(tmp)
for f in glob.glob('classes/*.class'): open(tmp+'/'+os.path.basename(f),'wb').write(ns['fix'](open(f,'rb').read()))
print('backup', build('MSVstore_old', glob.glob(tmp+'/*.class')))
