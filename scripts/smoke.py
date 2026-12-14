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
            if len(switches)==1 and label=='Sesli oku':
                target=switches[0]
                if target.get('checked')==str(checked).lower():
                    a,b,c,d=map(int,re.findall(r'\d+',target.get('bounds')))
                    return ((a+c)//2,(b+d)//2)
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
wait('Konuş',240)
wait('Gemma 3 4B')
# Save a conversation before upgrading. Keep audio off during ARM translation.
adb('input','tap',*wait('Sesli oku',checked=True))
wait('Sesli oku',checked=False)
adb('input','tap',*wait('android.widget.EditText'))
adb('input','text','yardim')
adb('input','tap',*wait('Gönder'))
wait('Tekrar dinle')
print("Beta 13 saved a turn, upgrading without uninstall",flush=True)
subprocess.run(['adb','install','-r','Saglik-Dostum-0.20.0-beta.14-arm64-v8a.apk'],check=True)
assert 'versionName=0.20.0-beta.14' in adb('dumpsys','package',pkg)
launch()
wait('Konuş',240)
wait('Gemma 3 4B')
print('Gemma 3 4B selected by default after offline upgrade',flush=True)
adb('input','tap',*wait('Ekle'))
for option in ('Fotoğraf çek','Galeriden seç','Dosya seç'):
    wait(option)
adb('input','tap',*wait('Vazgeç'))
wait('Konuş')
print('Attachment actions accessible offline',flush=True)
adb('input','tap',*wait('Ayarlar'))
wait('Gemma 3 4B IT')
assert 'MedGemma' not in adb('cat','/sdcard/screen.xml')
adb('input','keyevent',4)
wait('Konuş')
wait('Sesli oku',checked=False)
adb('am','force-stop',pkg)
launch()
wait('Gemma 3 4B')
wait('Sesli oku',checked=False)
print('Gemma 3 4B and auto-read preference retained across restart',flush=True)
adb('input','tap',*wait('Geçmiş'))
adb('input','tap',*wait('yardim'))
wait('Tekrar dinle')
print("Previous chat and auto-read setting retained after restart",flush=True)
wait('Gemma 3 4B')
adb('input','tap',*wait('android.widget.EditText'))
adb('input','text','Yardim')
wait('Gönder')
adb('input','tap',*wait('Gönder'))
wait('Yardim',90)
wait('Tekrar dinle')
adb('am','force-stop',pkg)
launch()
wait('Gemma 3 4B')
wait('Sesli oku',checked=False)
print('Offline upgrade, old history, Gemma 3 model, local help reply and cold restart OK')

# Use the deterministic local response to avoid testing ARM model performance on x86.
# No tap on the replay button is allowed between send and playback.
for i in range(5): adb('input','keyevent',24)
adb('input','tap',*wait('Sesli oku',checked=False))
wait('Sesli oku',checked=True)
adb('input','tap',*wait('android.widget.EditText'))
adb('input','text','yardim')
adb('input','tap',*wait('Gönder'))
wait('Sesli okuyorum',180)
wait('Tekrar dinle',180)
print('Automatic playback started after send without replay tap',flush=True)

adb('input','tap',*wait('Ayarlar'))
adb('input','tap',*wait('Gemma 3 4B IT'))
adb('input','keyevent',4)
adb('am','force-stop',pkg)
launch()
wait('Gemma 3 4B')
wait('Konuş')
print('Confirmed Gemma 3 4B across restart',flush=True)

# Exercise the standalone package only on a disposable CI emulator.
import os
if os.environ.get('GITHUB_ACTIONS')=='true' and adb('getprop','ro.kernel.qemu')=='1':
    subprocess.run(['adb','uninstall',pkg],check=True)
    subprocess.run(['adb','install','-g','Saglik-Dostum-0.20.0-beta.14-arm64-v8a.apk'],check=True)
    launch()
    adb('input','tap',*wait('Kabul et ve başla'))
    wait('Konuş',240)
    adb('input','tap',*wait('Gemma 3 4B'))
    wait('Gemma 3 4B IT')
    screen=adb('cat','/sdcard/screen.xml')
    assert 'Huihui 0,8B' not in screen and 'Qwen3.5 0,8B' not in screen
    print('Clean offline install prepared Gemma 3 4B without legacy models',flush=True)

    # Probe the real controls on the silent emulator, without injecting a question.
    adb('input','keyevent',4)
    talk=wait('Konuş')
    adb('input','tap',*talk)
    time.sleep(.35)
    adb('uiautomator','dump','/sdcard/record.xml')
    nodes=list(xml.fromstring(adb('cat','/sdcard/record.xml')).iter('node'))
    buttons={node.get('text'):list(map(int,re.findall(r'\d+',node.get('bounds'))))
             for node in nodes if node.get('text') in ('İptal','Dur')}
    if buttons:
        left,right=buttons['İptal'],buttons['Dur']
        assert left[2]<right[0] and abs(left[1]-right[1])<5
        adb('input','tap',(left[0]+left[2])//2,(left[1]+left[3])//2)
        wait('Konuş')
        print('Left cancel and right finish visible, recording cancelled',flush=True)
    else:
        print('Silent AVD did not hold recording open. Check controls with the Robolectric microphone fixture.',flush=True)
