#!/usr/bin/env python3
"""Writes the line icons as vector drawables (24 x 24, 2 px round strokes)."""
import os
I = {
 'search':'M10,4a6,6 0 1,0 0.01,0M14.5,14.5L20,20',
 'gear':'M4,7H14M18,7H20M4,17H6M10,17H20M16,5V9M8,15V19',
 'back':'M15,5L8,12L15,19',
 'more':'M12,5V5.01M12,12V12.01M12,19V19.01',
 'letter':'M3,6H21V19H3ZM3,7L12,14L21,7',
 'hide':'M3,3L21,21M10,6C16,5 20,9 21.5,12L19,15.5M6.5,7.5C4.5,9 3,11 2.5,12C5,17 10,19 15.5,17.5',
 'size':'M4,12H20M12,3V9M9,6.5L12,9.5L15,6.5M12,21V15M9,17.5L12,14.5L15,17.5',
 'merge':'M4,4H14V14H4ZM10,14V20H20V10H14',
 'sign':'M3,20H21M5,15C8,5 11,4 11,8S7,16 10,15S13,11 14,13S17,14 19,12',
 'photo':'M3,5H21V19H3ZM3,16L9,11L13,15L16,12.5L21,16.5M16,9H16.01',
 'reply':'M9,6L4,11L9,16M4,11H15C18,11 20,13 20,16V18',
 'idcard':'M3,5H21V19H3ZM8.5,9a1.5,1.5 0 1,0 0.01,0M6,15.5C6.5,13.5 10.5,13.5 11,15.5M14,10H18M14,14H18',
 'text':'M4,8V4H8M16,4H20V8M20,16V20H16M8,20H4V16M8,9H16M12,9V16',
 'send':'M21,3L10,14M21,3L14.5,21L10,14L3,9.5Z',
 'rotate':'M4,12a8,8 0 1,0 3,-6.3M7,2V6H11',
 'trash':'M4,7H20M9,7V4H15V7M6,7L7,20H17L18,7',
 'left':'M19,12H5M11,6L5,12L11,18',
 'right':'M5,12H19M13,6L19,12L13,18',
 'split':'M5,3H14V9M14,3L19,8V13M19,8H14M5,3V13M12,21V15M9,18H15',
 'plus':'M12,5V19M5,12H19',
 'bell':'M6,16V11C6,7.5 8.5,5 12,5S18,7.5 18,11V16L20,18H4ZM10.5,21H13.5',
 'date':'M4,6H20V20H4ZM4,10.5H20M8,3V7M16,3V7',
 'lock':'M5,11H19V21H5ZM8,11V8a4,4 0 0,1 8,0V11',
 'qr':'M4,4H10V10H4ZM14,4H20V10H14ZM4,14H10V20H4ZM14,14H15M19,14H20M14,19V20M17,17V17.01M20,20V20.01',
 'pdf':'M6,3H14L19,8V21H6ZM14,3V8H19M9,13H16M9,17H14',
 'chat':'M4,20L5.5,16A8,8 0 1,1 8.5,19Z',
 'mail':'M3,6H21V19H3ZM3,7L12,14L21,7',
 'save':'M12,4V15M7,10L12,15L17,10M4,20H20',
 'print':'M7,9V3H17V9M7,17H4V9H20V17H17M7,14H17V21H7Z',
 'share':'M12,15V3M8,7L12,3L16,7M5,12V20H19V12',
}
d = os.path.join(os.path.dirname(__file__), '..', 'app', 'src', 'main', 'res', 'drawable')
os.makedirs(d, exist_ok=True)
for n, p in I.items():
    with open(os.path.join(d, f'ic_{n}.xml'), 'w') as f:
        f.write(f'''<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24">
  <path android:pathData="{p}" android:strokeColor="#FF10201C" android:strokeWidth="2" android:strokeLineCap="round" android:strokeLineJoin="round"/>
</vector>
''')
