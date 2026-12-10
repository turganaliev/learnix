import { useState, useEffect } from 'react';
import api from './api';

/** How long the server may take to answer before we say anything about it. */
const QUIET_PERIOD_MS = 2500;

/**
 * Pings the API as soon as the page loads and reports whether it is slow to
 * answer.
 *
 * On the free hosting tier the server is stopped while nobody is using it and
 * needs about a minute to come back. Calling it here means that minute runs
 * while the visitor is reading the sign-in page, instead of starting when they
 * press a button and looking like a broken site.
 *
 * Nothing is said for the first couple of seconds, so a server that is already
 * running produces no flicker.
 */
export default function useBackendWakeup() {
    const [waking, setWaking] = useState(false);

    useEffect(() => {
        let settled = false;

        const timer = setTimeout(() => {
            if (!settled) setWaking(true);
        }, QUIET_PERIOD_MS);

        api.get('/health')
            .catch(() => { /* The sign-in attempt will surface any real problem. */ })
            .finally(() => {
                settled = true;
                clearTimeout(timer);
                setWaking(false);
            });

        return () => {
            settled = true;
            clearTimeout(timer);
        };
    }, []);

    return waking;
}
