#!/bin/sh
# Debug helper: opens the app, picks photo N (1-based grid index in the picker), waits, dumps depth.
# usage: tools/test_photo.sh <x> <y> <name>
export MSYS_NO_PATHCONV=1
ADB=/c/Users/erhan/AppData/Local/Android/Sdk/platform-tools/adb
S="C:/Users/erhan/AppData/Local/Temp/claude/s/560107665547/scratchpad"
$ADB shell am force-stop com.maximasoft.deepix
$ADB shell am start -n com.maximasoft.deepix/.ui.MainActivity >/dev/null
sleep 11
$ADB shell input tap 540 1788
sleep 7
$ADB shell input tap $1 $2
sleep ${4:-20}
$ADB exec-out screencap -p > $S/$3_editor.png
ID=$($ADB exec-out run-as com.maximasoft.deepix ls -t files/projects | tr -s ' \n' '\n' | grep -v scene_ | head -1)
$ADB exec-out run-as com.maximasoft.deepix cat files/projects/$ID/depth.bin > $S/$3.bin
$ADB exec-out run-as com.maximasoft.deepix cat files/projects/$ID/photo.jpg > $S/$3.jpg
cd $S && python -c "
import struct, array, sys
from PIL import Image
n=sys.argv[1]
b=open(n+'.bin','rb').read()
m,w,h=struct.unpack('>iii',b[:12])
a=array.array('H'); a.frombytes(b[12:]); a.byteswap()
im=Image.new('L',(w,h)); im.putdata([v>>8 for v in a])
ph=Image.open(n+'.jpg').resize((w,h))
out=Image.new('RGB',(w*2,h)); out.paste(ph,(0,0)); out.paste(im.convert('RGB'),(w,0)); out.thumbnail((1600,1600)); out.save(n+'_depth.jpg')
" $3
