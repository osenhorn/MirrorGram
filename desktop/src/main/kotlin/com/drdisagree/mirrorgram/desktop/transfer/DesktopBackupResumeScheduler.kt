package com.drdisagree.MirrorGram.desktop.transfer

import com.drdisagree.MirrorGram.core.transfer.BackupResumeScheduler

class DesktopBackupResumeScheduler : BackupResumeScheduler {
    override fun resumeWhen(chargingOnly: Boolean, wifiOnly: Boolean) = Unit
}

