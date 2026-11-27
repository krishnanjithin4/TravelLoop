-- Migration to support missing fields for Travel Loop

-- Update posts table
ALTER TABLE posts ADD COLUMN IF NOT EXISTS sub_type TEXT;
ALTER TABLE posts ADD COLUMN IF NOT EXISTS origin_address TEXT;
ALTER TABLE posts ADD COLUMN IF NOT EXISTS origin_place_id TEXT;
ALTER TABLE posts ADD COLUMN IF NOT EXISTS dest_address TEXT;
ALTER TABLE posts ADD COLUMN IF NOT EXISTS dest_place_id TEXT;
ALTER TABLE posts ADD COLUMN IF NOT EXISTS is_flexible_time BOOLEAN DEFAULT FALSE;
ALTER TABLE posts ADD COLUMN IF NOT EXISTS departure_date DATE;
ALTER TABLE posts ADD COLUMN IF NOT EXISTS contribution_amount NUMERIC;
ALTER TABLE posts ADD COLUMN IF NOT EXISTS currency TEXT DEFAULT 'OMR';
ALTER TABLE posts ADD COLUMN IF NOT EXISTS vehicle_model TEXT;
ALTER TABLE posts ADD COLUMN IF NOT EXISTS vehicle_type TEXT;
ALTER TABLE posts ADD COLUMN IF NOT EXISTS vehicle_details TEXT;
ALTER TABLE posts ADD COLUMN IF NOT EXISTS has_ac BOOLEAN DEFAULT TRUE;
ALTER TABLE posts ADD COLUMN IF NOT EXISTS languages TEXT[];
ALTER TABLE posts ADD COLUMN IF NOT EXISTS contact_method TEXT DEFAULT 'In-app Chat';
ALTER TABLE posts ADD COLUMN IF NOT EXISTS preferences JSONB DEFAULT '{}';
ALTER TABLE posts ADD COLUMN IF NOT EXISTS airport_name TEXT;
ALTER TABLE posts ADD COLUMN IF NOT EXISTS flight_number TEXT;
ALTER TABLE posts ADD COLUMN IF NOT EXISTS office_name TEXT;
ALTER TABLE posts ADD COLUMN IF NOT EXISTS event_name TEXT;
ALTER TABLE posts ADD COLUMN IF NOT EXISTS is_recurring BOOLEAN DEFAULT FALSE;
ALTER TABLE posts ADD COLUMN IF NOT EXISTS recurring_days INTEGER[];
ALTER TABLE posts ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW();

-- Create join_requests table
CREATE TABLE IF NOT EXISTS join_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    post_id UUID REFERENCES posts(id) ON DELETE CASCADE,
    sender_id UUID REFERENCES auth.users(id) ON DELETE CASCADE,
    owner_id UUID REFERENCES auth.users(id) ON DELETE CASCADE,
    seats_requested INTEGER DEFAULT 1,
    status TEXT DEFAULT 'PENDING',
    message TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

-- Create journeys table
CREATE TABLE IF NOT EXISTS journeys (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    post_id UUID REFERENCES posts(id) ON DELETE CASCADE,
    host_id UUID REFERENCES auth.users(id) ON DELETE CASCADE,
    status TEXT DEFAULT 'SCHEDULED',
    start_time TIMESTAMP WITH TIME ZONE,
    completion_time TIMESTAMP WITH TIME ZONE,
    current_lat DOUBLE PRECISION,
    current_lng DOUBLE PRECISION,
    last_location_update TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

-- Update saved_places table
ALTER TABLE saved_places ADD COLUMN IF NOT EXISTS place_id TEXT;
ALTER TABLE saved_places ADD COLUMN IF NOT EXISTS category TEXT;

-- RLS Policies

-- Posts
ALTER TABLE posts ENABLE ROW LEVEL SECURITY;
CREATE POLICY "Public posts are viewable by everyone" ON posts FOR SELECT USING (status = 'Active');
CREATE POLICY "Users can create their own posts" ON posts FOR INSERT WITH CHECK (auth.uid() = user_id);
CREATE POLICY "Users can update their own posts" ON posts FOR UPDATE USING (auth.uid() = user_id);

-- Join Requests
ALTER TABLE join_requests ENABLE ROW LEVEL SECURITY;
CREATE POLICY "Users can view their sent/received requests" ON join_requests
    FOR SELECT USING (auth.uid() = sender_id OR auth.uid() = owner_id);
CREATE POLICY "Users can create requests" ON join_requests FOR INSERT WITH CHECK (auth.uid() = sender_id);
CREATE POLICY "Relevant users can update requests" ON join_requests
    FOR UPDATE USING (auth.uid() = sender_id OR auth.uid() = owner_id);

-- Journeys
ALTER TABLE journeys ENABLE ROW LEVEL SECURITY;
CREATE POLICY "Participants can view journey" ON journeys
    FOR SELECT USING (
        auth.uid() = host_id OR
        EXISTS (SELECT 1 FROM join_requests WHERE post_id = journeys.post_id AND sender_id = auth.uid() AND status = 'ACCEPTED')
    );
CREATE POLICY "Host can update journey" ON journeys FOR UPDATE USING (auth.uid() = host_id);

-- Saved Places
ALTER TABLE saved_places ENABLE ROW LEVEL SECURITY;
CREATE POLICY "Users can manage their own saved places" ON saved_places
    USING (auth.uid() = user_id);
