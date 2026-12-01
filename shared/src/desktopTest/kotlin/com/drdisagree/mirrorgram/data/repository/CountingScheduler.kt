package com.drdisagree.MirrorGram.data.repository

import com.drdisagree.MirrorGram.core.publish.PublishScheduler

internal class CountingScheduler : PublishScheduler {
    var kicks = 0
    override fun kick() {
        kicks++
    }
}

