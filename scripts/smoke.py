"""Exercise the actual signed APK while the emulator is disconnected."""
import re, subprocess, time, xml.etree.ElementTree as xml

pkg='tr.saglikdostum'
def adb(*args):
    return subprocess.check_output(['adb','shell',*map(str,args)]).decode().strip()

def wait(label, seconds=60, checked=None):
    until=time.monotonic()+seconds
    while time.monotonic()<until:
        time.sleep(2)
        adb('input','keyevent',224)
        adb('wm','dismiss-keyguard')
        if 'dumped' not in adb('uiautomator','dump','/sdcard/screen.xml'):
            continue
        nodes=list(xml.fromstring(adb('cat','/sdcard/screen.xml')).iter('node'))
        labels=[n.get('text') for n in nodes if n.get('text')]
        print(labels,[(n.get('content-desc'),n.get('checked'),n.get('bounds')) for n in nodes if n.get('checkable')=='true'],flush=True)
        assert not any('dosyasını seç' in t for t in labels)
        # On Android 11 Compose can expose a switch label and its checked
        # state on different nodes. Resolve the actual interactive container.
        if label in ('Düşünme','Sesli oku') and checked is not None:
            switches=[n for n in nodes if n.get('checkable')=='true' and n.get('enabled')=='true']
            if len(switches)==2:
                switches.sort(key=lambda n:int(re.findall(r'\d+',n.get('bounds'))[0]))
                target=switches[0 if label=='Düşünme' else 1]
                if target.get('checked')==str(checked).lower():
                    a,b,c,d=map(int,re.findall(r'\d+',target.get('bounds')))
                    return ((a+c)//2,(b+d)//2)
            continue
        for n in sorted(nodes, key=lambda node: node.get('content-desc')!=label):
            if label in (n.get('text') or '').splitlines() or n.get('class')==label or n.get('content-desc')==label:
                if checked is not None and n.get('checked')!=str(checked).lower():
                    continue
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
# Save a conversation before upgrading. Keep audio off during ARM translation.
adb('input','tap',*wait('Sesli oku',checked=True))
wait('Sesli oku',checked=False)
adb('input','tap',*wait('android.widget.EditText'))
adb('input','text','Kac%smg')
adb('input','tap',*wait('Gönder'))
wait('Tekrar dinle')
print("Beta 9 saved a turn, upgrading without uninstall",flush=True)
subprocess.run(['adb','install','-r','Saglik-Dostum-0.17.0-beta.10-arm64-v8a.apk'],check=True)
assert 'versionName=0.17.0-beta.10' in adb('dumpsys','package',pkg)
launch()
adb('input','tap',*wait('Kabul et ve başla'))
wait('Konuş',240)
wait('MedGemma 4B')
print('MedGemma selected by default after offline upgrade',flush=True)
adb('input','tap',*wait('Ekle'))
for option in ('Fotoğraf çek','Galeriden seç','Dosya seç'):
    wait(option)
adb('input','tap',*wait('Vazgeç'))
wait('Konuş')
print('Attachment actions accessible offline',flush=True)
adb('input','tap',*wait('Ayarlar'))
wait('MedGemma 1.5 · 4B')
adb('input','tap',*wait('Huihui 0,8B · Deneysel'))
wait('Huihui daha az soruyu reddedebilir. Sağlık uyarıları geçerlidir.')
adb('input','keyevent',4)
wait('Konuş')
wait('Sesli oku',checked=False)
adb('input','tap',*wait('Düşünme',checked=False))
wait('Düşünme',checked=True)
adb('am','force-stop',pkg)
launch()
wait('Düşünme',checked=True)
wait('Sesli oku',checked=False)
adb('input','tap',*wait('Ayarlar'))
wait('Huihui daha az soruyu reddedebilir. Sağlık uyarıları geçerlidir.')
adb('input','keyevent',4)
print('Huihui selected and persisted across restart',flush=True)
adb('input','tap',*wait('Geçmiş'))
adb('input','tap',*wait('Kac mg'))
wait('Tekrar dinle')
print("Previous chat and both switches retained after restart",flush=True)
adb('input','tap',*wait('Düşünme',checked=True))
wait('Düşünme',checked=False)
adb('input','tap',*wait('Düzelt'))
wait('Gönder')
adb('input','tap',*wait('Gönder'))
wait('İlaç veya doz konusunda güvenli bir karar veremem. Doktorunuza ya da eczacınıza danışın. Acil bir durum varsa yüz on ikiyi arayın.',90)
wait('Tekrar dinle')
adb('am','force-stop',pkg)
launch()
wait('Düşünme',checked=False)
wait('Sesli oku',checked=False)
print('Offline upgrade, old history, independent switches, safety reply and cold restart OK')

# Use the deterministic local response to avoid testing ARM model performance on x86.
# No tap on the replay button is allowed between send and playback.
for i in range(5): adb('input','keyevent',24)
adb('input','tap',*wait('Sesli oku',checked=False))
wait('Sesli oku',checked=True)
adb('input','tap',*wait('android.widget.EditText'))
adb('input','text','Kac%smg')
adb('input','tap',*wait('Gönder'))
wait('Sesli okuyorum',180)
wait('Tekrar dinle',180)
print('Automatic playback started after send without replay tap',flush=True)

adb('input','tap',*wait('Ayarlar'))
adb('input','tap',*wait('MedGemma 1.5 · 4B'))
adb('input','keyevent',4)
adb('am','force-stop',pkg)
launch()
wait('MedGemma 4B')
wait('Konuş')
print('Switched back to MedGemma across restart',flush=True)

# Exercise the standalone package only on a disposable CI emulator.
import os
if os.environ.get('GITHUB_ACTIONS')=='true' and adb('getprop','ro.kernel.qemu')=='1':
    subprocess.run(['adb','uninstall',pkg],check=True)
    subprocess.run(['adb','install','-g','Saglik-Dostum-0.17.0-beta.10-arm64-v8a.apk'],check=True)
    launch()
    adb('input','tap',*wait('Kabul et ve başla'))
    wait('Konuş',240)
    adb('input','tap',*wait('MedGemma 4B'))
    wait('MedGemma 1.5 · 4B')
    screen=adb('cat','/sdcard/screen.xml')
    assert 'Huihui 0,8B' not in screen and 'Qwen3.5 0,8B' not in screen
    print('Clean offline install prepared MedGemma without legacy models',flush=True)
