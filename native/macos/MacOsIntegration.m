#import <Cocoa/Cocoa.h>
#import <jni.h>

static void setMenuItemTitle(NSMenu *menu, NSInteger index, NSString *title) {
    if (index >= 0 && index < [menu numberOfItems]) {
        [[menu itemAtIndex:index] setTitle:title];
    }
}

JNIEXPORT void JNICALL
Java_fr_abdelnaim_skriptide_MacOsIntegration_localizeApplicationMenuNative(
        JNIEnv *env,
        jclass type
) {
    dispatch_async(dispatch_get_main_queue(), ^{
        NSMenu *mainMenu = [NSApp mainMenu];
        if ([mainMenu numberOfItems] == 0) {
            return;
        }

        NSMenu *applicationMenu = [[mainMenu itemAtIndex:0] submenu];
        if (applicationMenu == nil) {
            return;
        }

        NSInteger itemCount = [applicationMenu numberOfItems];
        if (itemCount >= 11) {
            setMenuItemTitle(applicationMenu, 0, @"À propos de Skript IDE");
            setMenuItemTitle(applicationMenu, 2, @"Préférences…");
            setMenuItemTitle(applicationMenu, 4, @"Services");
            setMenuItemTitle(applicationMenu, 6, @"Masquer Skript IDE");
            setMenuItemTitle(applicationMenu, 7, @"Masquer les autres");
            setMenuItemTitle(applicationMenu, 8, @"Tout afficher");
            setMenuItemTitle(applicationMenu, 10, @"Quitter Skript IDE");
            return;
        }

        for (NSMenuItem *item in [applicationMenu itemArray]) {
            NSString *action = NSStringFromSelector([item action]);
            if ([action isEqualToString:@"orderFrontStandardAboutPanel:"]) {
                [item setTitle:@"À propos de Skript IDE"];
            } else if ([action isEqualToString:@"hide:"]) {
                [item setTitle:@"Masquer Skript IDE"];
            } else if ([action isEqualToString:@"hideOtherApplications:"]) {
                [item setTitle:@"Masquer les autres"];
            } else if ([action isEqualToString:@"unhideAllApplications:"]) {
                [item setTitle:@"Tout afficher"];
            } else if ([action isEqualToString:@"terminate:"]) {
                [item setTitle:@"Quitter Skript IDE"];
            }
        }
    });
}
