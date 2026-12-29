'use client';

import { useId, useState } from 'react';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';

/** Show only when publication requires a license. Retry the same publication with the number. */
export function DriverLicensePrompt({
  onPublish,
  onCancel,
}: {
  onPublish: (licenseNumber: string) => Promise<void>;
  onCancel: () => void;
}) {
  const id = useId();
  const [pending, setPending] = useState(false);
  const [error, setError] = useState('');

  return (
    <form
      className="space-y-4"
      onSubmit={async (event) => {
        event.preventDefault();
        const number = String(
          new FormData(event.currentTarget).get('licenseNumber') ?? '',
        ).trim();
        if (!number) {
          setError('Enter your license number.');
          return;
        }
        setPending(true);
        setError('');
        try {
          await onPublish(number);
        } catch {
          setError('Could not publish this ride. Please try again.');
        } finally {
          setPending(false);
        }
      }}
    >
      <p>
        Before you publish your first ride, enter your driving license number.
        It stays off your public profile.
      </p>
      <label htmlFor={id}>Driving license number</label>
      <Input
        id={id}
        name="licenseNumber"
        autoComplete="off"
        required
        maxLength={50}
        disabled={pending}
      />
      {error && <p role="alert">{error}</p>}
      <div className="flex gap-2">
        <Button type="submit" disabled={pending}>
          {pending ? 'Publishing…' : 'Publish ride'}
        </Button>
        <Button
          type="button"
          variant="outline"
          disabled={pending}
          onClick={onCancel}
        >
          Cancel
        </Button>
      </div>
    </form>
  );
}
