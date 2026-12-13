"""Exercise the actual signed APK while the emulator is disconnected."""
import re, subprocess, time, xml.etree.ElementTree as xml

pkg='tr.saglikdostum'
def adb(*args):
    return subprocess.check_output(['adb','shell',*map(str,args)]).decode().strip()

def wait(label, seconds=60):
    until=time.monotonic()+seconds
    while time.monotonic()<until:
        time.sleep(2)
        adb('input','keyevent',224)
        adb('wm','dismiss-keyguard')
        if 'dumped' not in adb('uiautomator','dump','/sdcard/screen.xml'):
            continue
        nodes=list(xml.fromstring(adb('cat','/sdcard/screen.xml')).iter('node'))
        labels=[n.get('text') for n in nodes if n.get('text')]
        print(labels,flush=True)
        assert not any('dosyasını seç' in t for t in labels)
        for n in sorted(nodes, key=lambda node: node.get('content-desc')!=label):
            if label in (n.get('text') or '').splitlines() or n.get('class')==label or n.get('content-desc')==label:
                a,b,c,d=map(int,re.findall(r'\d+',n.get('bounds')))
                return ((a+c)//2,(b+d)//2)
        if 'nexuslauncher' in adb('dumpsys','window','|','grep','mCurrentFocus'):
            adb('am','force-stop','com.google.android.apps.nexuslauncher')
            launch()
    raise RuntimeError(label)

def launch():
    print(adb('am','start','-W','-n',pkg+'/.MainActivity'))

launch()
adb('input','tap',*wait('Kabul et ve başla'))
wait('Konuş',230)
print("Beta 4 is ready, updating without removing data")
subprocess.run(['adb','install','-r','Saglik-Dostum-0.12.0-beta.5-arm64-v8a.apk'],check=True)
assert 'versionName=0.12.0-beta.5' in adb('dumpsys','package',pkg)
launch()
wait('Konuş',120)
adb('input','tap',*wait('Sesli oku'))
adb('input','tap',*wait('android.widget.EditText'))
adb('input','text','Kac%smg')
point=wait('Gönder')
adb('input','tap',*point)
wait('İlaç veya doz konusunda güvenli bir karar veremem. Doktorunuza ya da eczacınıza danışın. Acil bir durum varsa yüz on ikiyi arayın.',90)
print('Offline typed input and matching visible medication safety reply OK')
wait('Konuş',120)
adb('input','tap',*wait('Düzelt'))
wait('Gönder')
adb('am','force-stop',pkg)
launch()
wait('Konuş')
adb('input','tap',*wait('Geçmiş'))
adb('input','tap',*wait('Kac mg'))
wait('Tekrar dinle')
print("Reopened offline conversation after force stop",flush=True)
point=wait('Konuş')
adb('input','swipe',*point,*point,1100)
adb('input','tap',*wait('Sesi dene'))
wait('Doğal ses denemesi bitti.',250)
adb('am','force-stop',pkg)
launch()
wait('Konuş')
print('Upgrade, offline text, editing, history, Seslen and cold restart OK')
