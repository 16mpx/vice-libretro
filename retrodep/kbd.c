#include "libretro-core.h"

#include "kbd.h"
#include "joystick.h"
#include "keyboard.h"
#include "autostart.h"
#include "machine.h"

extern unsigned retro_key_event_state[RETROK_LAST];

static int kbd_get_modifier()
{
   int ret = 0;

   if (retro_key_event_state[RETROK_LSHIFT]) {
      ret |= KBD_MOD_LSHIFT;
   }
   if (retro_key_event_state[RETROK_RSHIFT]) {
      ret |= KBD_MOD_RSHIFT;
   }
   if (retro_key_event_state[RETROK_LALT]) {
      ret |= KBD_MOD_LALT;
   }
   if (retro_key_event_state[RETROK_RALT]) {
      ret |= KBD_MOD_RALT;
   }
   if (retro_key_event_state[RETROK_LCTRL]) {
      ret |= KBD_MOD_LCTRL;
   }

   return ret;
}

void kbd_handle_keydown(int kcode)
{
   keyboard_key_pressed((signed long)kcode, kbd_get_modifier());
}

void kbd_handle_keyup(int kcode)
{
   keyboard_key_released((signed long)kcode, kbd_get_modifier());
}

signed long kbd_arch_keyname_to_keynum(char *keyname)
{
   return (signed long)atoi(keyname);
}

const char *kbd_arch_keynum_to_keyname(signed long keynum)
{
   static char keyname[20];

   memset(keyname, 0, 20);

   sprintf(keyname, "%li", keynum);

   return keyname;
}

void kbd_arch_init()
{
   keyboard_clear_keymatrix();
}

void kbd_initialize_numpad_joykeys(int* joykeys)
{
}

/* Used by the Android app, whose on-screen keyboards press keys by their
   position in the emulated keyboard matrix. Row -3 is RESTORE. CAPS LOCK of the C128 is a switch: pressed
   means down, whatever the key map has for it. */
void retro_key_matrix(int row, int col, int pressed)
{
   if (row == KBD_ROW_CAPSLOCK && col == KBD_COL_CAPSLOCK)
      keyboard_custom_key_set(KBD_CUSTOM_CAPS, pressed);
   else
      keyboard_set_keyarr_any(row, col, pressed);
}

/* For the reset menu of the Android app: 1 soft, 2 hard, 3 cartridge freeze.
   The core's own soft reset starts a PRG again, which takes the disk out of the drive. */
extern void emu_reset(int type);
void retro_machine_reset(int type)
{
   if (type == 1)
   {
      autostart_reset();
      keyboard_clear_keymatrix();
      machine_trigger_reset(MACHINE_RESET_MODE_RESET_CPU);
   }
   else
      emu_reset(type);
}
