import React, { useEffect, useState } from 'react';
import { Phone, Plus, ShieldAlert, User as UserIcon, Users } from 'lucide-react';
import { Button, Card, CardContent, CardHeader, Input, useToast } from '../../components/ui';
import { useAuth } from '../../store/AuthContext';
import { profileService } from '../../services/profileService';
import { extrasService } from '../../services/rideService';
import type { EmergencyContact, GroupRide } from '../../types/models';

export const ProfilePage: React.FC = () => {
  const { user, refreshUser, updateLocalUser } = useAuth();
  const { showToast } = useToast();

  const [name, setName] = useState(user?.name || '');
  const [bio, setBio] = useState(user?.bio || '');
  const [isSaving, setIsSaving] = useState(false);

  const [contacts, setContacts] = useState<EmergencyContact[]>([]);
  const [contactName, setContactName] = useState('');
  const [phone, setPhone] = useState('');
  const [relation, setRelation] = useState('Family');

  const [groups, setGroups] = useState<GroupRide[]>([]);
  const [groupTitle, setGroupTitle] = useState('');
  const [groupDest, setGroupDest] = useState('');

  useEffect(() => {
    refreshUser();
    if (!user?.id) return;
    extrasService.getEmergencyContacts(user.id).then(setContacts).catch(() => {});
    extrasService.getGroupRides().then(setGroups).catch(() => {});
  }, [user?.id, refreshUser]);

  const handleSaveProfile = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!user?.id) return;
    setIsSaving(true);
    try {
      await profileService.updateProfile(user.id, { name: name.trim(), bio: bio.trim() });
      updateLocalUser({ name: name.trim(), bio: bio.trim() });
      showToast('Profile updated in MySQL!', 'success');
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'Unable to update profile.', 'error');
    } finally {
      setIsSaving(false);
    }
  };

  const handleAddContact = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!user?.id || !contactName.trim() || !phone.trim()) return;
    try {
      await extrasService.addEmergencyContact(user.id, {
        contactName: contactName.trim(),
        phoneNumber: phone.trim(),
        relationship: relation.trim(),
      });
      showToast('Emergency contact added!', 'success');
      setContactName('');
      setPhone('');
      const list = await extrasService.getEmergencyContacts(user.id);
      setContacts(list);
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'Failed to add contact.', 'error');
    }
  };

  const handleCreateGroup = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!user?.id || !groupTitle.trim() || !groupDest.trim()) return;
    try {
      await extrasService.createGroupRide({
        creatorId: user.id,
        title: groupTitle.trim(),
        destination: groupDest.trim(),
        rideDate: 'Upcoming Weekend',
        maxRiders: 12,
        description: 'MotoNav group ride',
      });
      showToast('Group ride created!', 'success');
      setGroupTitle('');
      setGroupDest('');
      const list = await extrasService.getGroupRides();
      setGroups(list);
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'Failed to create group ride.', 'error');
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-extrabold text-[var(--text-primary)]">Rider Profile</h1>
        <p className="text-sm text-[var(--text-secondary)] mt-0.5">
          {user?.email} • Member since {user?.memberSince || '2025'}
        </p>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Profile Form */}
        <Card>
          <CardHeader title="Account Information" subtitle="Synced with MySQL users table" />
          <CardContent>
            <form onSubmit={handleSaveProfile} className="space-y-4">
              <Input
                label="Rider Name"
                value={name}
                onChange={(e) => setName(e.target.value)}
                icon={<UserIcon className="w-4 h-4" />}
              />
              <Input
                label="Rider Bio"
                value={bio}
                onChange={(e) => setBio(e.target.value)}
                placeholder="Tell fellow riders about your touring style"
              />
              <Button type="submit" isLoading={isSaving}>
                Save Changes
              </Button>
            </form>
          </CardContent>
        </Card>

        {/* Emergency Contacts */}
        <Card>
          <CardHeader
            title="Emergency Contacts (ICE)"
            subtitle="Stored in emergency_contacts"
            action={<ShieldAlert className="w-5 h-5 text-[#EF4444]" />}
          />
          <CardContent className="space-y-4">
            <form onSubmit={handleAddContact} className="grid grid-cols-1 sm:grid-cols-4 gap-2">
              <Input placeholder="Name" value={contactName} onChange={(e) => setContactName(e.target.value)} />
              <Input placeholder="Phone" value={phone} onChange={(e) => setPhone(e.target.value)} />
              <Input placeholder="Relation" value={relation} onChange={(e) => setRelation(e.target.value)} />
              <Button type="submit" leftIcon={<Plus className="w-4 h-4" />}>
                Add
              </Button>
            </form>
            <div className="space-y-2">
              {contacts.length === 0 ? (
                <p className="text-xs text-[var(--text-secondary)]">No emergency contacts added yet.</p>
              ) : (
                contacts.map((c) => (
                  <div
                    key={c.id}
                    className="p-3 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-color)] flex items-center justify-between text-xs"
                  >
                    <div>
                      <p className="font-bold text-[var(--text-primary)]">{c.contact_name}</p>
                      <p className="text-[var(--text-secondary)]">{c.relationship || 'Contact'}</p>
                    </div>
                    <span className="text-[var(--accent-bright)] flex items-center gap-1 font-semibold">
                      <Phone className="w-3.5 h-3.5" /> {c.phone_number}
                    </span>
                  </div>
                ))
              )}
            </div>
          </CardContent>
        </Card>
      </div>

      {/* Group Rides */}
      <Card>
        <CardHeader
          title="Group Rides"
          subtitle="Community tours from group_rides"
          action={<Users className="w-5 h-5 text-[var(--accent)]" />}
        />
        <CardContent className="space-y-4">
          <form onSubmit={handleCreateGroup} className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <Input placeholder="Ride Title" value={groupTitle} onChange={(e) => setGroupTitle(e.target.value)} />
            <Input placeholder="Destination" value={groupDest} onChange={(e) => setGroupDest(e.target.value)} />
            <Button type="submit" leftIcon={<Plus className="w-4 h-4" />}>
              Create Group Ride
            </Button>
          </form>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3">
            {groups.map((g) => (
              <div key={g.id} className="p-4 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-color)] space-y-1">
                <p className="font-bold text-sm text-[var(--text-primary)]">{g.title}</p>
                <p className="text-xs text-[var(--accent-bright)]">{g.destination}</p>
                <p className="text-xs text-[var(--text-secondary)]">
                  {g.ride_date} • {g.current_riders}/{g.max_riders} riders
                </p>
              </div>
            ))}
          </div>
        </CardContent>
      </Card>
    </div>
  );
};
