#!/data/data/com.termux/files/usr/bin/bash
# ============================================================
#  devmode.sh — Toggle Developer Options & USB Debugging
#  Requires: Termux with root access on Android 16
# ============================================================

# ── Colors ───────────────────────────────────────────────────
RED='\033[1;31m'
GREEN='\033[1;32m'
YELLOW='\033[1;33m'
CYAN='\033[1;36m'
BOLD='\033[1m'
DIM='\033[2m'
RESET='\033[0m'

# ── Helpers ──────────────────────────────────────────────────
get_setting() {
    su -c "settings get global $1" 2>/dev/null
}

set_setting() {
    su -c "settings put global $1 $2" 2>/dev/null
}

status_icon() {
    if [ "$1" = "1" ]; then
        echo -e "${GREEN}● ON${RESET}"
    else
        echo -e "${RED}○ OFF${RESET}"
    fi
}

clear_screen() {
    printf '\033[2J\033[H'
}

# ── Root Check ───────────────────────────────────────────────
check_root() {
    if ! su -c "id" >/dev/null 2>&1; then
        echo -e "${RED}${BOLD}✖ Root access denied.${RESET}"
        echo -e "${DIM}  Make sure Termux has been granted superuser permission.${RESET}"
        exit 1
    fi
}

# ── Read Current State ───────────────────────────────────────
read_state() {
    DEV_OPTIONS=$(get_setting "development_settings_enabled")
    USB_DEBUG=$(get_setting "adb_enabled")
    # Treat null/empty as 0 (off)
    [ "$DEV_OPTIONS" = "null" ] || [ -z "$DEV_OPTIONS" ] && DEV_OPTIONS=0
    [ "$USB_DEBUG" = "null" ] || [ -z "$USB_DEBUG" ] && USB_DEBUG=0
}

# ── Draw Menu ────────────────────────────────────────────────
draw_menu() {
    read_state

    local dev_status
    local usb_status
    dev_status=$(status_icon "$DEV_OPTIONS")
    usb_status=$(status_icon "$USB_DEBUG")

    clear_screen
    echo -e "${CYAN}${BOLD}"
    echo "  ╔══════════════════════════════════════╗"
    echo "  ║      Developer Mode Toggle v1.0      ║"
    echo "  ╠══════════════════════════════════════╣"
    echo -e "  ║  ${RESET}Developer Options:  ${dev_status}${CYAN}${BOLD}              ║"
    echo -e "  ║  ${RESET}USB Debugging:      ${usb_status}${CYAN}${BOLD}              ║"
    echo "  ╠══════════════════════════════════════╣"
    echo -e "  ║  ${RESET}${BOLD}[1]${RESET} Toggle Both ${GREEN}ON${RESET}${CYAN}${BOLD}                  ║"
    echo -e "  ║  ${RESET}${BOLD}[2]${RESET} Toggle Both ${RED}OFF${RESET}${CYAN}${BOLD}                 ║"
    echo -e "  ║  ${RESET}${BOLD}[3]${RESET} Toggle Developer Options${CYAN}${BOLD}         ║"
    echo -e "  ║  ${RESET}${BOLD}[4]${RESET} Toggle USB Debugging${CYAN}${BOLD}              ║"
    echo -e "  ║  ${RESET}${DIM}[0] Exit${RESET}${CYAN}${BOLD}                              ║"
    echo "  ╚══════════════════════════════════════╝"
    echo -e "${RESET}"
}

# ── Actions ──────────────────────────────────────────────────
toggle_both_on() {
    set_setting "development_settings_enabled" 1
    set_setting "adb_enabled" 1
    echo -e "\n  ${GREEN}${BOLD}✔ Developer Options & USB Debugging turned ON${RESET}"
    sleep 1
}

toggle_both_off() {
    set_setting "adb_enabled" 0
    set_setting "development_settings_enabled" 0
    echo -e "\n  ${RED}${BOLD}✔ Developer Options & USB Debugging turned OFF${RESET}"
    sleep 1
}

toggle_dev_options() {
    read_state
    if [ "$DEV_OPTIONS" = "1" ]; then
        set_setting "development_settings_enabled" 0
        echo -e "\n  ${YELLOW}${BOLD}✔ Developer Options turned OFF${RESET}"
    else
        set_setting "development_settings_enabled" 1
        echo -e "\n  ${YELLOW}${BOLD}✔ Developer Options turned ON${RESET}"
    fi
    sleep 1
}

toggle_usb_debug() {
    read_state
    if [ "$USB_DEBUG" = "1" ]; then
        set_setting "adb_enabled" 0
        echo -e "\n  ${YELLOW}${BOLD}✔ USB Debugging turned OFF${RESET}"
    else
        set_setting "adb_enabled" 1
        echo -e "\n  ${YELLOW}${BOLD}✔ USB Debugging turned ON${RESET}"
    fi
    sleep 1
}

# ── Main Loop ────────────────────────────────────────────────
main() {
    check_root

    while true; do
        draw_menu
        echo -ne "  ${BOLD}Select an option [0-4]:${RESET} "
        read -r choice

        case "$choice" in
            1) toggle_both_on   ;;
            2) toggle_both_off  ;;
            3) toggle_dev_options ;;
            4) toggle_usb_debug ;;
            0)
                clear_screen
                echo -e "  ${DIM}Goodbye.${RESET}\n"
                exit 0
                ;;
            *)
                echo -e "\n  ${RED}Invalid option.${RESET}"
                sleep 0.5
                ;;
        esac
    done
}

main
