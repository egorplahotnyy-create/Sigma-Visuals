package dev.visualclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import java.util.List;

/** Команды в чате, начинающиеся с точки. Сообщения с точкой на сервер не уходят. */
public final class Commands {
    /** Возвращает true, если сообщение можно отправлять на сервер. */
    public static boolean handle(String message) {
        if (!message.startsWith(".")) return true;
        String[] a = message.substring(1).trim().split("\\s+");
        switch (a[0].toLowerCase()) {
            case "cfg" -> cfg(a);
            case "bind" -> bind(a);
            case "toggle", "t" -> toggle(a);
            case "discord" -> discord(a);
            case "help", "" -> help();
            default -> say("§cНеизвестная команда. Список: .help");
        }
        return false;
    }

    private static void say(String text) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) mc.player.sendMessage(Text.literal("§b[VC]§r " + text), false);
    }

    private static void help() {
        say(".cfg save [имя] - сохранить конфиг");
        say(".cfg load [имя] - загрузить, .cfg list - список");
        say(".bind <функция> <клавиша|none> - назначить бинд (например .bind Killer r)");
        say(".toggle <функция> - включить или выключить");
        say(".discord <Application ID> - ID приложения для статуса");
    }

    private static void cfg(String[] a) {
        String sub = a.length > 1 ? a[1].toLowerCase() : "";
        String name = a.length > 2 ? a[2] : "default";
        switch (sub) {
            case "save" -> say("Конфиг сохранён: §a" + Config.saveProfile(name));
            case "load" -> say(Config.loadProfile(name) ? "Конфиг загружен: §a" + name : "§cКонфиг не найден: " + name);
            case "list" -> {
                List<String> list = Config.profiles();
                say(list.isEmpty() ? "Сохранённых конфигов нет" : "Конфиги: " + String.join(", ", list));
            }
            default -> say("Использование: .cfg save|load|list [имя]");
        }
    }

    private static void bind(String[] a) {
        if (a.length < 3) {
            say("Использование: .bind <функция> <клавиша|none>");
            return;
        }
        Module m = Module.byName(a[1]);
        int key = Binds.parse(a[2]);
        if (m == null) {
            say("§cНет такой функции: " + a[1]);
        } else if (key == -2) {
            say("§cНеизвестная клавиша: " + a[2] + " (примеры: g, f4, right.shift, none)");
        } else {
            m.key = key;
            Config.save();
            say(m.title + ": бинд " + (key < 0 ? "снят" : "§a" + Binds.name(key)));
        }
    }

    private static void toggle(String[] a) {
        Module m = a.length > 1 ? Module.byName(a[1]) : null;
        if (m == null) {
            say("§cУкажите функцию: .toggle <функция>");
            return;
        }
        m.enabled = !m.enabled;
        Config.save();
        say(m.title + (m.enabled ? " §aON" : " §cOFF"));
    }

    private static void discord(String[] a) {
        if (a.length < 2 || !a[1].matches("\\d{15,25}")) {
            say("Укажите Application ID (только цифры): .discord <id>");
            return;
        }
        Config.discordId = a[1];
        Config.save();
        say("ID сохранён. Включите функцию Discord в меню или командой .toggle Discord");
    }
}
