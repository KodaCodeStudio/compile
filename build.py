import os, subprocess, pathlib, zipfile, pycdlib, io, hashlib
P = pathlib.Path
os.chdir(P(__file__).resolve().parent)
csc = P(os.environ["WINDIR"]) / "Microsoft.NET/Framework64/v4.0.30319/csc.exe"
for name, kind in [('Setup','exe'),('BoyaRoute','winexe')]:
    subprocess.run([str(csc),'/nologo','/optimize+', '/target:'+kind, '/out:'+name+'.exe','Router.cs'],check=True)
subprocess.run([str(P('Setup.exe').resolve()),'check'],check=True)
files = ['Setup.exe','BoyaRoute.exe','Router.cs','README.md','build.py']
for mode in ['Install','Check','Remove']:
    file = mode+'.cmd'
    P(file).write_bytes(('@echo off\r\n"%~dp0Setup.exe" '+mode.lower()+'\r\npause\r\n').encode())
    files.append(file)
iso=pycdlib.PyCdlib()
iso.new(interchange_level=3,joliet=3,vol_ident='BOYA_ROUTE')
with zipfile.ZipFile('BoyaRoute.zip','w',zipfile.ZIP_DEFLATED) as z:
    for f in files:
        z.write(f)
        iso.add_file(f,iso_path='/'+f.upper()+';1',joliet_path='/'+f)
iso.write('BoyaRoute.iso')
iso.close()
iso=pycdlib.PyCdlib()
iso.open('BoyaRoute.iso')
with zipfile.ZipFile('BoyaRoute.zip') as z:
    for f in files:
        b=io.BytesIO()
        iso.get_file_from_iso_fp(b,joliet_path='/'+f)
        assert b.getvalue()==P(f).read_bytes()==z.read(f)
iso.close()
for f in ['BoyaRoute.zip','BoyaRoute.iso']:
    print(f,hashlib.sha256(P(f).read_bytes()).hexdigest())
