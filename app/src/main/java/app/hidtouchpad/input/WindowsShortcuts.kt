package app.hidtouchpad.input

data class WindowsShortcut(
    val id: String,
    val label: String,
    val chord: String,
    val modifiers: Int,
    val usage: Int,
)

object WindowsShortcuts {
    const val KEY_C = KeyMapper.KEY_A + ('c' - 'a')
    const val KEY_D = KeyMapper.KEY_A + ('d' - 'a')
    const val KEY_E = KeyMapper.KEY_A + ('e' - 'a')
    const val KEY_F = KeyMapper.KEY_A + ('f' - 'a')
    const val KEY_I = KeyMapper.KEY_A + ('i' - 'a')
    const val KEY_L = KeyMapper.KEY_A + ('l' - 'a')
    const val KEY_R = KeyMapper.KEY_A + ('r' - 'a')
    const val KEY_S = KeyMapper.KEY_A + ('s' - 'a')
    const val KEY_T = KeyMapper.KEY_A + ('t' - 'a')
    const val KEY_V = KeyMapper.KEY_A + ('v' - 'a')
    const val KEY_W = KeyMapper.KEY_A + ('w' - 'a')
    const val KEY_X = KeyMapper.KEY_A + ('x' - 'a')
    const val KEY_Y = KeyMapper.KEY_A + ('y' - 'a')
    const val KEY_Z = KeyMapper.KEY_A + ('z' - 'a')
    const val KEY_F4 = 0x3D
    const val KEY_DELETE = 0x4C
    const val KEY_PRINT_SCREEN = 0x46

    val lock = WindowsShortcut("lock", "Lock", "Win+L", KeyMapper.MOD_LEFT_GUI, KEY_L)
    val showDesktop = WindowsShortcut("desktop", "Desktop", "Win+D", KeyMapper.MOD_LEFT_GUI, KEY_D)
    val taskView = WindowsShortcut("task_view", "Task view", "Win+Tab", KeyMapper.MOD_LEFT_GUI, KeyMapper.KEY_TAB)
    val altTab = WindowsShortcut("alt_tab", "Alt+Tab", "Alt+Tab", KeyMapper.MOD_LEFT_ALT, KeyMapper.KEY_TAB)
    val taskManager = WindowsShortcut(
        "task_manager",
        "Task Manager",
        "Ctrl+Shift+Esc",
        KeyMapper.MOD_LEFT_CTRL or KeyMapper.MOD_LEFT_SHIFT,
        KeyMapper.KEY_ESC,
    )
    val ctrlAltDel = WindowsShortcut(
        "ctrl_alt_del",
        "Ctrl+Alt+Del",
        "Ctrl+Alt+Del",
        KeyMapper.MOD_LEFT_CTRL or KeyMapper.MOD_LEFT_ALT,
        KEY_DELETE,
    )
    val run = WindowsShortcut("run", "Run", "Win+R", KeyMapper.MOD_LEFT_GUI, KEY_R)
    val settings = WindowsShortcut("settings", "Settings", "Win+I", KeyMapper.MOD_LEFT_GUI, KEY_I)
    val explorer = WindowsShortcut("explorer", "Explorer", "Win+E", KeyMapper.MOD_LEFT_GUI, KEY_E)
    val snip = WindowsShortcut(
        "snip",
        "Snip",
        "Win+Shift+S",
        KeyMapper.MOD_LEFT_GUI or KeyMapper.MOD_LEFT_SHIFT,
        KEY_S,
    )
    val clipboard = WindowsShortcut("clipboard", "Clipboard", "Win+V", KeyMapper.MOD_LEFT_GUI, KEY_V)
    val emoji = WindowsShortcut("emoji", "Emoji", "Win+.", KeyMapper.MOD_LEFT_GUI, KeyMapper.KEY_PERIOD)
    val start = WindowsShortcut("start", "Start", "Win", KeyMapper.MOD_LEFT_GUI, 0)
    val printScreen = WindowsShortcut("print_screen", "Print Screen", "Print Screen", KeyMapper.MOD_NONE, KEY_PRINT_SCREEN)

    val closeWindow = WindowsShortcut("close", "Close", "Alt+F4", KeyMapper.MOD_LEFT_ALT, KEY_F4)
    val maximize = WindowsShortcut("maximize", "Maximize", "Win+Up", KeyMapper.MOD_LEFT_GUI, KeyMapper.KEY_UP)
    val minimize = WindowsShortcut("minimize", "Minimize", "Win+Down", KeyMapper.MOD_LEFT_GUI, KeyMapper.KEY_DOWN)
    val snapLeft = WindowsShortcut("snap_left", "Snap left", "Win+Left", KeyMapper.MOD_LEFT_GUI, KeyMapper.KEY_LEFT)
    val snapRight = WindowsShortcut("snap_right", "Snap right", "Win+Right", KeyMapper.MOD_LEFT_GUI, KeyMapper.KEY_RIGHT)
    val monitorLeft = WindowsShortcut(
        "monitor_left",
        "Monitor ←",
        "Win+Shift+Left",
        KeyMapper.MOD_LEFT_GUI or KeyMapper.MOD_LEFT_SHIFT,
        KeyMapper.KEY_LEFT,
    )
    val monitorRight = WindowsShortcut(
        "monitor_right",
        "Monitor →",
        "Win+Shift+Right",
        KeyMapper.MOD_LEFT_GUI or KeyMapper.MOD_LEFT_SHIFT,
        KeyMapper.KEY_RIGHT,
    )

    val copy = WindowsShortcut("copy", "Copy", "Ctrl+C", KeyMapper.MOD_LEFT_CTRL, KEY_C)
    val cut = WindowsShortcut("cut", "Cut", "Ctrl+X", KeyMapper.MOD_LEFT_CTRL, KEY_X)
    val paste = WindowsShortcut("paste", "Paste", "Ctrl+V", KeyMapper.MOD_LEFT_CTRL, KEY_V)
    val undo = WindowsShortcut("undo", "Undo", "Ctrl+Z", KeyMapper.MOD_LEFT_CTRL, KEY_Z)
    val redo = WindowsShortcut("redo", "Redo", "Ctrl+Y", KeyMapper.MOD_LEFT_CTRL, KEY_Y)
    val selectAll = WindowsShortcut("select_all", "Select all", "Ctrl+A", KeyMapper.MOD_LEFT_CTRL, KeyMapper.KEY_A)
    val find = WindowsShortcut("find", "Find", "Ctrl+F", KeyMapper.MOD_LEFT_CTRL, KEY_F)
    val save = WindowsShortcut("save", "Save", "Ctrl+S", KeyMapper.MOD_LEFT_CTRL, KEY_S)

    val newTab = WindowsShortcut("new_tab", "New tab", "Ctrl+T", KeyMapper.MOD_LEFT_CTRL, KEY_T)
    val closeTab = WindowsShortcut("close_tab", "Close tab", "Ctrl+W", KeyMapper.MOD_LEFT_CTRL, KEY_W)
    val reopenTab = WindowsShortcut(
        "reopen_tab",
        "Reopen tab",
        "Ctrl+Shift+T",
        KeyMapper.MOD_LEFT_CTRL or KeyMapper.MOD_LEFT_SHIFT,
        KEY_T,
    )
    val nextTab = WindowsShortcut("next_tab", "Next tab", "Ctrl+Tab", KeyMapper.MOD_LEFT_CTRL, KeyMapper.KEY_TAB)
    val prevTab = WindowsShortcut(
        "prev_tab",
        "Prev tab",
        "Ctrl+Shift+Tab",
        KeyMapper.MOD_LEFT_CTRL or KeyMapper.MOD_LEFT_SHIFT,
        KeyMapper.KEY_TAB,
    )
    val refresh = WindowsShortcut("refresh", "Refresh", "F5", KeyMapper.MOD_NONE, KeyMapper.KEY_F5)
    val addressBar = WindowsShortcut("address", "Address bar", "Ctrl+L", KeyMapper.MOD_LEFT_CTRL, KEY_L)
    val escape = WindowsShortcut("escape", "Esc", "Esc", KeyMapper.MOD_NONE, KeyMapper.KEY_ESC)

    val system = listOf(
        lock, showDesktop, taskView, altTab, taskManager, ctrlAltDel, run, settings,
        explorer, snip, clipboard, emoji, start, printScreen,
    )
    val window = listOf(closeWindow, maximize, minimize, snapLeft, snapRight, monitorLeft, monitorRight)
    val edit = listOf(copy, cut, paste, undo, redo, selectAll, find, save)
    val browser = listOf(newTab, closeTab, reopenTab, nextTab, prevTab, refresh, addressBar, escape)

    val all: List<WindowsShortcut> = system + window + edit + browser
}
