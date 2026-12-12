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
        for n in nodes:
            if n.get('text')==label:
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
point=wait('Konuş',200)
adb('input','swipe',*point,*point,1100)
adb('input','tap',*wait('Erkek sesini dene'))
wait('Doğal ses denemesi bitti.',100)
adb('am','force-stop',pkg)
launch()
wait('Konuş')
print('Offline setup, neural voice and cold restart OK')
