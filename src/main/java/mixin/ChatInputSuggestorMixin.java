package com.necrozd.client.mixin;

import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.necrozd.client.command.Command;
import com.necrozd.client.command.CommandManager;
import net.minecraft.client.gui.screen.ChatInputSuggestor;
import net.minecraft.client.gui.widget.TextFieldWidget;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Locale;
import java.util.concurrent.CompletableFuture;

/**
 * Intercepts TAB-completion in the chat input. When the user types '.' followed by
 * a partial command name, we inject matching client-side commands into the vanilla
 * suggestion list alongside server commands.
 */
@Mixin(ChatInputSuggestor.class)
public abstract class ChatInputSuggestorMixin {

    @Shadow
    @Final
    private TextFieldWidget textField;

    @Shadow
    private CompletableFuture<Suggestions> pendingSuggestions;

    @Shadow
    private boolean windowActive;

    @Inject(method = "refresh()V", at = @At("HEAD"))
    private void necrozd$injectClientCommands(CallbackInfo ci) {
        String text = this.textField.getText();
        if (text == null || !text.startsWith(CommandManager.PREFIX) || text.length() < 1) {
            return;
        }

        String body = text.substring(1);
        int spaceIdx = body.indexOf(' ');
        String token;
        int commandStart;

        if (spaceIdx < 0) {
            token = body;
            commandStart = 1;
        } else {
            token = "";
            commandStart = 1 + spaceIdx + 1;
        }

        String lowerToken = token.toLowerCase(Locale.ROOT);

        SuggestionsBuilder builder = new SuggestionsBuilder(text, commandStart);

        boolean any = false;
        for (Command command : CommandManager.all()) {
            String name = command.name();
            if (lowerToken.isEmpty() || name.toLowerCase(Locale.ROOT).startsWith(lowerToken)) {
                builder.suggest(name);
                any = true;
            }
            for (String alias : command.aliases()) {
                if (lowerToken.isEmpty() || alias.toLowerCase(Locale.ROOT).startsWith(lowerToken)) {
                    builder.suggest(alias);
                    any = true;
                }
            }
        }

        if (!any) {
            return;
        }

        // Replace vanilla pending suggestions with our completed future.
        this.pendingSuggestions = builder.buildFuture();
        this.windowActive = true;
    }
}