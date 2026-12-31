package com.saimvibecoder.typewriterkeyboard;

import android.text.InputType;

/** Decides what the keyboard may do in a text box. Pure, so the privacy test can check it. */
final class FieldRules {
    static final int NO_PERSONALIZED_LEARNING = 0x1000000;       // EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING (incognito tabs)
    final boolean secret, mail, url, raw, plain, privateField;

    FieldRules(int inputType, int imeOptions) {
        int cls = inputType & InputType.TYPE_MASK_CLASS, var = inputType & InputType.TYPE_MASK_VARIATION;
        boolean text = cls == InputType.TYPE_CLASS_TEXT;
        secret = text && (var == InputType.TYPE_TEXT_VARIATION_PASSWORD || var == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD || var == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD)
            || cls == InputType.TYPE_CLASS_NUMBER && var == InputType.TYPE_NUMBER_VARIATION_PASSWORD;
        mail = text && (var == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS || var == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS);
        url = text && var == InputType.TYPE_TEXT_VARIATION_URI;
        raw = cls == InputType.TYPE_NULL;
        plain = mail || url || !text || (inputType & InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS) != 0;
        privateField = (imeOptions & NO_PERSONALIZED_LEARNING) != 0;
    }

    /** Recent emoji: same promise as words, for ghost mode, incognito tabs and passwords. */
    boolean mayRememberEmoji(boolean ghost) { return !ghost && !secret && !privateField; }

    boolean mayLearn(boolean learnOn, boolean ghost) { return learnOn && !ghost && !secret && !plain && !privateField; }
}
