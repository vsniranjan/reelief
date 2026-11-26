# SPDX-License-Identifier: GPL-3.0-only
.class public final Ldev/niranjan/reelblocker/prototype/BlockedFragment457;
.super LX/08Fy;

.field private final session:LX/0jtN;

.method public static allowsSingle(Lcom/instagram/clips/intf/ClipsViewerConfig;)Z
    .locals 1
    invoke-static {}, Ldev/niranjan/reelblocker/prototype/ReeliefPreferences;->limitReels()Z
    move-result v0
    if-eqz v0, :unlimited
    if-eqz p0, :blocked
    iget-object v0, p0, Lcom/instagram/clips/intf/ClipsViewerConfig;->A00:Lcom/instagram/clips/intf/ClipsViewerSource;
    invoke-static {v0}, Ldev/niranjan/reelblocker/prototype/PrototypeUi;->allowsSingle(Ljava/lang/Enum;)Z
    move-result v0
    return v0
    :blocked
    const/4 v0, 0x0
    return v0
    :unlimited
    const/4 v0, 0x1
    return v0
.end method

.method public static allowsSingleFromBundle(Landroid/os/Bundle;)Z
    .locals 2
    invoke-static {}, Ldev/niranjan/reelblocker/prototype/ReeliefPreferences;->limitReels()Z
    move-result v0
    if-eqz v0, :unlimited
    if-eqz p0, :blocked
    const-string v0, "ClipsViewerLauncher.KEY_CONFIG"
    invoke-virtual {p0, v0}, Landroid/os/Bundle;->getParcelable(Ljava/lang/String;)Landroid/os/Parcelable;
    move-result-object v0
    instance-of v1, v0, Lcom/instagram/clips/intf/ClipsViewerConfig;
    if-eqz v1, :blocked
    check-cast v0, Lcom/instagram/clips/intf/ClipsViewerConfig;
    invoke-static {v0}, Ldev/niranjan/reelblocker/prototype/BlockedFragment457;->allowsSingle(Lcom/instagram/clips/intf/ClipsViewerConfig;)Z
    move-result v0
    if-eqz v0, :blocked
    const-string v1, "ClipsViewerLauncher.ARG_CLIPS_NO_PARENT_CLIPS_TAB"
    invoke-virtual {p0, v1, v0}, Landroid/os/Bundle;->putBoolean(Ljava/lang/String;Z)V
    return v0
    :blocked
    const/4 v0, 0x0
    return v0
    :unlimited
    const/4 v0, 0x1
    return v0
.end method

# IgFragment's no-arg constructor also lets FragmentManager restore this panel.
.method public constructor <init>()V
    .locals 1
    invoke-direct {p0}, LX/08Fy;-><init>()V
    invoke-static {p0}, LX/01xP;->A02(Landroidx/fragment/app/Fragment;)LX/0jtN;
    move-result-object v0
    iput-object v0, p0, Ldev/niranjan/reelblocker/prototype/BlockedFragment457;->session:LX/0jtN;
    return-void
.end method

.method public static create(Landroid/os/Bundle;Lcom/instagram/common/session/UserSession;)LX/08Fy;
    .locals 2
    new-instance v0, Landroid/os/Bundle;
    if-nez p0, :copy
    invoke-direct {v0}, Landroid/os/Bundle;-><init>()V
    goto :ready
    :copy
    invoke-direct {v0, p0}, Landroid/os/Bundle;-><init>(Landroid/os/Bundle;)V
    :ready
    invoke-static {v0, p1}, LX/01xP;->A03(Landroid/os/Bundle;LX/01xo;)V
    new-instance v1, Ldev/niranjan/reelblocker/prototype/BlockedFragment457;
    invoke-direct {v1}, Ldev/niranjan/reelblocker/prototype/BlockedFragment457;-><init>()V
    invoke-virtual {v1, v0}, Landroidx/fragment/app/Fragment;->setArguments(Landroid/os/Bundle;)V
    return-object v1
.end method

.method public getModuleName()Ljava/lang/String;
    .locals 1
    const-string v0, "reel_blocker"
    return-object v0
.end method

.method public getSession()LX/01xo;
    .locals 1
    iget-object v0, p0, Ldev/niranjan/reelblocker/prototype/BlockedFragment457;->session:LX/0jtN;
    invoke-interface {v0}, LX/0jtN;->getValue()Ljava/lang/Object;
    move-result-object v0
    check-cast v0, LX/01xo;
    return-object v0
.end method

.method public onCreateView(Landroid/view/LayoutInflater;Landroid/view/ViewGroup;Landroid/os/Bundle;)Landroid/view/View;
    .locals 1
    invoke-virtual {p0}, Landroidx/fragment/app/Fragment;->requireActivity()Landroidx/fragment/app/FragmentActivity;
    move-result-object v0
    invoke-static {v0}, Ldev/niranjan/reelblocker/prototype/PrototypeUi;->createBlockedView(Landroid/app/Activity;)Landroid/view/View;
    move-result-object v0
    return-object v0
.end method
