'use client';

import { useState } from 'react';
import { useAuth } from '@/lib/auth/hooks';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';

export function CompleteProfile() {
  const { completeProfile } = useAuth();
  const [pending, setPending] = useState(false);
  const [failed, setFailed] = useState(false);
  return (
    <form
      aria-label="Complete profile"
      className="rounded-xl border bg-card p-6 space-y-4"
      onSubmit={async (event) => {
        event.preventDefault();
        const data = new FormData(event.currentTarget);
        setFailed(false);
        setPending(true);
        try {
          await completeProfile({
            cin: String(data.get('cin')),
            phone: String(data.get('phone')),
            birthDate: String(data.get('birthDate')),
            sex: String(data.get('sex')),
          });
        } catch {
          setFailed(true);
        } finally {
          setPending(false);
        }
      }}
    >
      <h2 className="text-lg font-semibold">Complete your profile</h2>
      <div className="grid gap-4 sm:grid-cols-2">
        <label>
          CIN (8 digits)
          <Input name="cin" required pattern="[0-9]{8}" inputMode="numeric" />
        </label>
        <label>
          Phone number
          <Input
            name="phone"
            required
            type="tel"
            autoComplete="tel"
            minLength={8}
            maxLength={20}
          />
        </label>
        <label>
          Birth date
          <Input name="birthDate" required type="date" autoComplete="bday" />
        </label>
        <label>
          Sex
          <select
            className="block w-full border rounded-md p-2"
            name="sex"
            required
            defaultValue="NOT_SPECIFIED"
          >
            <option value="NOT_SPECIFIED">Prefer not to say</option>
            <option value="FEMALE">Female</option>
            <option value="MALE">Male</option>
            <option value="OTHER">Other</option>
          </select>
        </label>
      </div>
      {failed && (
        <p role="alert">
          Could not save your profile. Check your details and try again.
        </p>
      )}
      <Button disabled={pending} type="submit">
        {pending ? 'Saving…' : 'Save profile'}
      </Button>
    </form>
  );
}
